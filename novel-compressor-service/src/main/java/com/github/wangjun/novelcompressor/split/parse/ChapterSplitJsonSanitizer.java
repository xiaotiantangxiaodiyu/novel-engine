package com.github.wangjun.novelcompressor.split.parse;

import java.text.Normalizer;
import java.util.Optional;

/**
 * 对模型原始文本做轻量规范化与 JSON 子串提取；无外部 IO，适合并行多次尝试。
 */
public final class ChapterSplitJsonSanitizer {

	private ChapterSplitJsonSanitizer() {
	}

	/** 去 BOM、去 Markdown 围栏、trim */
	public static String stripBomAndFence(String raw) {
		if (raw == null) {
			return "";
		}
		String s = raw.strip();
		if (s.startsWith("\uFEFF")) {
			s = s.substring(1).strip();
		}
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
		return s.strip();
	}

	public static String unicodeNormalize(String s) {
		return Normalizer.normalize(s, Normalizer.Form.NFKC);
	}

	/**
	 * 从第一个「{」到最后一个「}」截取（对模型在 JSON 外包一层废话较有效）。
	 */
	public static Optional<String> extractOuterBraces(String s) {
		int start = s.indexOf('{');
		int end = s.lastIndexOf('}');
		if (start < 0 || end <= start) {
			return Optional.empty();
		}
		return Optional.of(s.substring(start, end + 1));
	}

	/**
	 * 从首个「{」起做括号深度匹配，避免字符串内「}」误截断（常见轻量修复策略）。
	 */
	public static Optional<String> extractBalancedObject(String s) {
		int start = s.indexOf('{');
		if (start < 0) {
			return Optional.empty();
		}
		int depth = 0;
		boolean inString = false;
		boolean escape = false;
		for (int i = start; i < s.length(); i++) {
			char c = s.charAt(i);
			if (escape) {
				escape = false;
				continue;
			}
			if (inString) {
				if (c == '\\') {
					escape = true;
				}
				else if (c == '"') {
					inString = false;
				}
				continue;
			}
			if (c == '"') {
				inString = true;
				continue;
			}
			if (c == '{') {
				depth++;
			}
			else if (c == '}') {
				depth--;
				if (depth == 0) {
					return Optional.of(s.substring(start, i + 1));
				}
			}
		}
		return Optional.empty();
	}

	/**
	 * 反复去掉对象/数组中非法的尾随逗号（有限次，防止死循环）。
	 */
	public static String removeTrailingCommas(String json) {
		String prev;
		String cur = json;
		for (int i = 0; i < 24; i++) {
			prev = cur;
			cur = prev.replaceAll(",\\s*}", "}").replaceAll(",\\s*]", "]");
			if (cur.equals(prev)) {
				break;
			}
		}
		return cur;
	}
}
