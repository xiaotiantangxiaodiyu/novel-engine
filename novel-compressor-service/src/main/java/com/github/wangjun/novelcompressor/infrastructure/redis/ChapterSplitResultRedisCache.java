package com.github.wangjun.novelcompressor.infrastructure.redis;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wangjun.novelcompressor.config.ChapterSplitProperties;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitRecovery;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitResolution;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitResult;
import com.github.wangjun.novelcompressor.split.support.ChapterSplitConsoleTrace;

/**
 * 文本摘要七键结果的 Redis 存取与缓存键计算；行为与原 {@code ChapterSplitService} 内联实现一致。
 */
@Component
public class ChapterSplitResultRedisCache {

	private final StringRedisTemplate stringRedisTemplate;
	private final ObjectMapper objectMapper;
	private final ChapterSplitProperties chapterSplitProperties;

	public ChapterSplitResultRedisCache(
			StringRedisTemplate stringRedisTemplate,
			ObjectMapper objectMapper,
			ChapterSplitProperties chapterSplitProperties) {
		this.stringRedisTemplate = stringRedisTemplate;
		this.objectMapper = objectMapper;
		this.chapterSplitProperties = chapterSplitProperties;
	}

	public String buildCacheKey(String normalizedText) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			byte[] part1 = md.digest(normalizedText.getBytes(StandardCharsets.UTF_8));
			String hash = HexFormat.of().formatHex(part1);
			return chapterSplitProperties.getRedisKeyPrefix()
					+ "pv" + chapterSplitProperties.getPromptVersion()
					+ ":" + hash;
		}
		catch (Exception e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "计算缓存键失败", e);
		}
	}

	public Optional<ChapterSplitResolution> getCached(String redisKey) {
		try {
			String json = stringRedisTemplate.opsForValue().get(redisKey);
			if (json == null || json.isBlank()) {
				return Optional.empty();
			}
			ChapterSplitResult r = objectMapper.readValue(json, ChapterSplitResult.class);
			ChapterSplitConsoleTrace.section("Redis GET 命中");
			ChapterSplitConsoleTrace.kv("缓存 JSON 长度", json.length());
			ChapterSplitConsoleTrace.line("缓存 JSON 预览:\n" + previewMultiline(json));
			return Optional.of(new ChapterSplitResolution(r, ChapterSplitRecovery.CACHED));
		}
		catch (Exception e) {
			ChapterSplitConsoleTrace.err("Redis GET 反序列化失败，将重新走模型", e);
			try {
				stringRedisTemplate.delete(redisKey);
			}
			catch (Exception del) {
				ChapterSplitConsoleTrace.err("删除损坏缓存键失败: " + redisKey, del);
			}
			return Optional.empty();
		}
	}

	public void put(String redisKey, ChapterSplitResult result) {
		try {
			String json = objectMapper.writeValueAsString(result);
			stringRedisTemplate.opsForValue().set(redisKey, json, chapterSplitProperties.getCacheTtl());
			ChapterSplitConsoleTrace.line("SET 成功，jsonLen=" + json.length());
		}
		catch (Exception e) {
			ChapterSplitConsoleTrace.err("Redis SET 失败（不影响本次 HTTP 响应）", e);
		}
	}

	private static String previewMultiline(String s) {
		if (s == null) {
			return "(null)";
		}
		String t = s.replace("\r\n", "\n").replace('\r', '\n');
		int n = t.length();
		int maxShow = 1000;
		if (n <= maxShow) {
			return t;
		}
		return t.substring(0, maxShow) + "\n…(后文省略，共 " + n + " 字符)";
	}
}
