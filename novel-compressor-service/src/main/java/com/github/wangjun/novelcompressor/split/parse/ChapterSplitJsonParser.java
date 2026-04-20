package com.github.wangjun.novelcompressor.split.parse;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitResult;

/**
 * 从模型原始输出中截取 JSON 对象并解析为 {@link ChapterSplitResult}。
 * <p>
 * 模型偶发包裹 Markdown 代码围栏，此处做剥离后再按首末花括号截取，降低解析失败率。
 */
public final class ChapterSplitJsonParser {

	private static final Set<String> KEYS = Set.of(
			"time", "place", "characters", "event", "coreClue", "foreshadowing", "interaction");

	private ChapterSplitJsonParser() {
	}

	/**
	 * 去掉常见 Markdown 围栏后，截取从第一个「{」到最后一个「}」的子串。
	 */
	public static String extractJsonObject(String raw) {
		if (raw == null) {
			return "";
		}
		String s = raw.strip();
		if (s.startsWith("```")) {
			int firstNl = s.indexOf('\n');
			if (firstNl > 0) {
				s = s.substring(firstNl + 1);
			}
			int fence = s.lastIndexOf("```");
			if (fence >= 0) {
				s = s.substring(0, fence).strip();
			}
		}
		int start = s.indexOf('{');
		int end = s.lastIndexOf('}');
		if (start < 0 || end <= start) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "模型输出中未找到 JSON 对象");
		}
		return s.substring(start, end + 1);
	}

	/**
	 * 严格模式解析：任一校验失败返回 empty，不抛异常，供并行恢复链路使用。
	 */
	public static Optional<ChapterSplitResult> tryParseStrict(String jsonObject, ObjectMapper objectMapper) {
		try {
			return Optional.of(parse(jsonObject, objectMapper));
		}
		catch (Exception e) {
			return Optional.empty();
		}
	}

	/**
	 * 宽松模式：标量（数字/布尔）转字符串；对象/数组仍拒绝，避免结构幻觉扩散。
	 */
	public static Optional<ChapterSplitResult> tryParseCoerced(String jsonObject, ObjectMapper objectMapper) {
		try {
			JsonNode root = objectMapper.readTree(jsonObject);
			if (!root.isObject()) {
				return Optional.empty();
			}
			if (root.size() != KEYS.size()) {
				return Optional.empty();
			}
			Map<String, String> map = new LinkedHashMap<>();
			for (String key : KEYS) {
				if (!root.has(key)) {
					return Optional.empty();
				}
				JsonNode v = root.get(key);
				String text = coerceToPlainString(v);
				if (text == null) {
					return Optional.empty();
				}
				map.put(key, text);
			}
			return Optional.of(new ChapterSplitResult(
					map.get("time"),
					map.get("place"),
					map.get("characters"),
					map.get("event"),
					map.get("coreClue"),
					map.get("foreshadowing"),
					map.get("interaction")));
		}
		catch (Exception e) {
			return Optional.empty();
		}
	}

	private static String coerceToPlainString(JsonNode v) {
		if (v == null || v.isNull()) {
			return "";
		}
		if (v.isTextual()) {
			return v.asText();
		}
		if (v.isNumber() || v.isBoolean()) {
			return v.asText();
		}
		return null;
	}

	public static ChapterSplitResult parse(String jsonObject, ObjectMapper objectMapper) {
		try {
			JsonNode root = objectMapper.readTree(jsonObject);
			if (!root.isObject()) {
				throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "根节点不是 JSON 对象");
			}
			Map<String, String> map = new LinkedHashMap<>();
			for (String key : KEYS) {
				if (!root.has(key)) {
					throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "缺少键: " + key);
				}
				JsonNode v = root.get(key);
				if (!v.isTextual()) {
					throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "键 " + key + " 必须为 JSON 字符串");
				}
				map.put(key, v.asText());
			}
			if (root.size() != KEYS.size()) {
				throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "不允许多余键，仅允许七个约定键");
			}
			return new ChapterSplitResult(
					map.get("time"),
					map.get("place"),
					map.get("characters"),
					map.get("event"),
					map.get("coreClue"),
					map.get("foreshadowing"),
					map.get("interaction"));
		}
		catch (ResponseStatusException e) {
			throw e;
		}
		catch (Exception e) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "JSON 解析失败: " + e.getMessage(), e);
		}
	}
}
