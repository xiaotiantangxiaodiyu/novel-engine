package com.github.wangjun.novelcompressor.split.parse;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.wangjun.novelcompressor.split.model.ChapterSplitResult;

/**
 * Ollama <a href="https://docs.ollama.com/capabilities/structured-outputs">structured outputs</a>：
 * 在 /api/chat 的 {@code format} 字段下发 JSON Schema，强制根对象恰好七键且值均为 string、禁止额外键。
 */
public final class ChapterSplitOllamaJsonSchema {

	/** 与 {@link ChapterSplitJsonParser}、提示词、{@link ChapterSplitResult} 一致 */
	public static final List<String> REQUIRED_KEYS = List.of(
			"time", "place", "characters", "event", "coreClue", "foreshadowing", "interaction");

	private ChapterSplitOllamaJsonSchema() {
	}

	public static Map<String, Object> responseSchemaMap() {
		Map<String, Object> props = new LinkedHashMap<>();
		for (String key : REQUIRED_KEYS) {
			props.put(key, Map.of("type", "string"));
		}
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "object");
		schema.put("properties", props);
		schema.put("required", REQUIRED_KEYS);
		schema.put("additionalProperties", false);
		return schema;
	}
}
