package com.github.wangjun.novelreader.chat;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class OllamaChatService {

	private final RestClient ollamaRestClient;
	private final ObjectMapper objectMapper;
	private final String model;

	public OllamaChatService(
			RestClient ollamaRestClient,
			ObjectMapper objectMapper,
			@Value("${app.ollama.model}") String model) {
		this.ollamaRestClient = ollamaRestClient;
		this.objectMapper = objectMapper;
		this.model = model;
	}

	public String complete(String userMessage) {
		Map<String, Object> body = Map.of(
				"model", model,
				"messages", List.of(Map.of("role", "user", "content", userMessage)),
				"stream", false);
		try {
			String raw = ollamaRestClient.post()
					.uri("/api/chat")
					.contentType(MediaType.APPLICATION_JSON)
					.body(body)
					.retrieve()
					.body(String.class);
			if (raw == null || raw.isBlank()) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from Ollama");
			}
			JsonNode root = objectMapper.readTree(raw);
			JsonNode message = root.path("message");
			String content = message.path("content").asText("");
			if (content.isBlank() && root.path("error").isTextual()) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, root.path("error").asText());
			}
			return content;
		}
		catch (ResponseStatusException e) {
			throw e;
		}
		catch (RestClientException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Ollama unreachable: " + e.getMessage(), e);
		}
		catch (Exception e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to parse Ollama response: " + e.getMessage(), e);
		}
	}
}
