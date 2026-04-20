package com.github.wangjun.novelcompressor.infrastructure.ollama;

/**
 * Ollama /api/chat 单次成功响应：供解析的合并正文 + 外层 HTTP JSON 原文。
 */
public record ChapterSplitOllamaRoundtrip(String mergedForParse, String rawHttpResponseBody) {
}
