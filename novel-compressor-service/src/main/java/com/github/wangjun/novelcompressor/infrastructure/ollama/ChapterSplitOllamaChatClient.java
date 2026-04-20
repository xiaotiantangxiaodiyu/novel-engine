package com.github.wangjun.novelcompressor.infrastructure.ollama;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wangjun.novelcompressor.config.ChapterSplitProperties;
import com.github.wangjun.novelcompressor.split.parse.ChapterSplitOllamaJsonSchema;
import com.github.wangjun.novelcompressor.split.support.ChapterSplitConsoleTrace;

/**
 * 文本摘要专用的 Ollama /api/chat 调用：think=false、可选 JSON Schema、可配置 {@code options}；对瞬时网络故障做有限次重试。
 */
@Component
public class ChapterSplitOllamaChatClient {

	private final RestClient ollamaRestClient;
	private final ObjectMapper objectMapper;
	private final String ollamaModel;
	private final ChapterSplitProperties chapterSplitProperties;

	public ChapterSplitOllamaChatClient(
			RestClient ollamaRestClient,
			ObjectMapper objectMapper,
			@Value("${app.ollama.model}") String ollamaModel,
			ChapterSplitProperties chapterSplitProperties) {
		this.ollamaRestClient = ollamaRestClient;
		this.objectMapper = objectMapper;
		this.ollamaModel = ollamaModel;
		this.chapterSplitProperties = chapterSplitProperties;
	}

	/**
	 * 非流式 /api/chat；仅对 {@link RestClientException} 重试，业务性 {@link ResponseStatusException} 不重试。
	 */
	public ChapterSplitOllamaRoundtrip chat(List<Map<String, String>> messages) {
		ChapterSplitConsoleTrace.section("Ollama 请求");
		ChapterSplitConsoleTrace.kv("POST", "/api/chat");
		ChapterSplitConsoleTrace.kv("model", ollamaModel);
		ChapterSplitConsoleTrace.kv("stream", false);
		ChapterSplitConsoleTrace.kv("messages.size", messages.size());
		int i = 0;
		for (Map<String, String> m : messages) {
			String role = m.getOrDefault("role", "?");
			String content = m.getOrDefault("content", "");
			ChapterSplitConsoleTrace.line("--- 消息[" + i++ + "] role=" + role + ", contentLen=" + content.length() + " ---");
			ChapterSplitConsoleTrace.line(previewMultiline(content));
		}
		if (chapterSplitProperties.isUseOllamaStructuredFormat()) {
			ChapterSplitConsoleTrace.line("已附加 Ollama format=JSON Schema（七键 string，additionalProperties:false）");
		}

		Map<String, Object> body = buildRequestBody(messages);
		int maxExtra = Math.max(0, chapterSplitProperties.getOllamaMaxRetriesOnNetwork());
		long baseDelay = Math.max(0L, chapterSplitProperties.getOllamaRetryBaseDelayMs());
		RestClientException lastNetwork = null;
		for (int attempt = 0; attempt <= maxExtra; attempt++) {
			try {
				return executeChatOnce(body);
			}
			catch (RestClientException e) {
				lastNetwork = e;
				if (attempt >= maxExtra) {
					break;
				}
				long sleep = baseDelay * (attempt + 1L);
				ChapterSplitConsoleTrace.line(
						"Ollama 网络类异常，将在 " + sleep + " ms 后重试 (" + (attempt + 1) + "/" + maxExtra + "): " + e.getMessage());
				sleepQuietly(sleep);
			}
		}
		throw new ResponseStatusException(
				HttpStatus.BAD_GATEWAY,
				"Ollama 不可达（已重试 " + maxExtra + " 次）: " + (lastNetwork == null ? "" : lastNetwork.getMessage()),
				lastNetwork);
	}

	private static void sleepQuietly(long ms) {
		if (ms <= 0) {
			return;
		}
		try {
			Thread.sleep(ms);
		}
		catch (InterruptedException ie) {
			Thread.currentThread().interrupt();
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "文本摘要被中断");
		}
	}

	private Map<String, Object> buildRequestBody(List<Map<String, String>> messages) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("model", ollamaModel);
		body.put("messages", messages);
		body.put("stream", false);
		body.put("think", false);
		if (chapterSplitProperties.isUseOllamaStructuredFormat()) {
			body.put("format", ChapterSplitOllamaJsonSchema.responseSchemaMap());
		}
		Map<String, Object> options = buildOllamaOptions();
		if (!options.isEmpty()) {
			body.put("options", options);
			ChapterSplitConsoleTrace.kv("options", options.toString());
		}
		return body;
	}

	/** 与 {@link ChapterSplitProperties} 对齐；仅含 Ollama 支持的键。 */
	private Map<String, Object> buildOllamaOptions() {
		Map<String, Object> options = new LinkedHashMap<>();
		options.put("temperature", chapterSplitProperties.getOllamaTemperature());
		options.put("top_p", chapterSplitProperties.getOllamaTopP());
		options.put("num_predict", chapterSplitProperties.getOllamaNumPredict());
		Integer topK = chapterSplitProperties.getOllamaTopK();
		if (topK != null) {
			options.put("top_k", topK);
		}
		Long seed = chapterSplitProperties.getOllamaSeed();
		if (seed != null) {
			options.put("seed", seed);
		}
		return options;
	}

	private ChapterSplitOllamaRoundtrip executeChatOnce(Map<String, Object> body) {
		String raw;
		try {
			raw = ollamaRestClient.post()
					.uri("/api/chat")
					.contentType(MediaType.APPLICATION_JSON)
					.body(body)
					.retrieve()
					.body(String.class);
		}
		catch (RestClientException e) {
			throw e;
		}
		if (raw == null || raw.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Ollama 返回空响应");
		}
		try {
			JsonNode root = objectMapper.readTree(raw);
			JsonNode message = root.path("message");
			String content = message.path("content").asText("");
			if (content.isBlank() && root.path("error").isTextual()) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, root.path("error").asText());
			}
			if (content.isBlank()) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Ollama 返回空 content");
			}
			ChapterSplitConsoleTrace.section("Ollama 响应（HTTP 层）");
			ChapterSplitConsoleTrace.kv("外层 JSON 长度", raw.length());
			ChapterSplitConsoleTrace.line("外层 JSON 预览:\n" + previewMultiline(raw));
			ChapterSplitConsoleTrace.section("Ollama 响应（业务层）");
			String thinking = message.path("thinking").asText("");
			ChapterSplitConsoleTrace.kv("message.thinking 长度", thinking.length());
			ChapterSplitConsoleTrace.kv("message.content 长度", content.length());
			return new ChapterSplitOllamaRoundtrip(mergeAssistantFieldsForJsonExtract(thinking, content), raw);
		}
		catch (JsonProcessingException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "解析 Ollama 外层 JSON 失败: " + e.getMessage(), e);
		}
	}

	private static String mergeAssistantFieldsForJsonExtract(String thinking, String content) {
		String t = thinking == null ? "" : thinking.strip();
		String c = content == null ? "" : content.strip();
		if (t.isEmpty()) {
			return c;
		}
		if (c.isEmpty()) {
			return t;
		}
		return t + "\n\n" + c;
	}

	private static String previewMultiline(String s) {
		if (s == null) {
			return "(null)";
		}
		String t = s.replace("\r\n", "\n").replace('\r', '\n');
		int n = t.length();
		int maxShow = 4000;
		if (n <= maxShow) {
			return t;
		}
		return t.substring(0, maxShow) + "\n…(后文省略，共 " + n + " 字符)";
	}
}
