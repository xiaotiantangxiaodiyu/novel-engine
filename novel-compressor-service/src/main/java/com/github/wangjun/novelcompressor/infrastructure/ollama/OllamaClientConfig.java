package com.github.wangjun.novelcompressor.infrastructure.ollama;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * 调用 Ollama 的 {@link RestClient}（本服务文本摘要）；连接/读超时由配置适配长推理。
 */
@Configuration
public class OllamaClientConfig {

	@Bean
	public ClientHttpRequestFactory ollamaHttpRequestFactory(
			@Value("${app.ollama.connect-timeout-ms:15000}") int connectTimeoutMs,
			@Value("${app.ollama.read-timeout-ms:180000}") int readTimeoutMs) {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(connectTimeoutMs);
		factory.setReadTimeout(readTimeoutMs);
		return factory;
	}

	@Bean
	public RestClient ollamaRestClient(
			@Value("${app.ollama.base-url}") String baseUrl,
			ClientHttpRequestFactory ollamaHttpRequestFactory) {
		String normalized = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
		return RestClient.builder()
				.baseUrl(normalized)
				.requestFactory(ollamaHttpRequestFactory)
				.build();
	}
}
