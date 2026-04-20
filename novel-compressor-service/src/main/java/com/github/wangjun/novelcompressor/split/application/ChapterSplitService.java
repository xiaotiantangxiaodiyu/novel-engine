package com.github.wangjun.novelcompressor.split.application;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.github.wangjun.novelcompressor.config.ChapterSplitProperties;
import com.github.wangjun.novelcompressor.infrastructure.ollama.ChapterSplitOllamaChatClient;
import com.github.wangjun.novelcompressor.infrastructure.ollama.ChapterSplitOllamaRoundtrip;
import com.github.wangjun.novelcompressor.infrastructure.redis.ChapterSplitResultRedisCache;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitResolution;
import com.github.wangjun.novelcompressor.split.parse.ChapterSplitRecoveryOrchestrator;
import com.github.wangjun.novelcompressor.split.support.ChapterSplitConsoleTrace;
import com.github.wangjun.novelcompressor.split.support.ChapterSplitPromptLoader;

/**
 * 文本摘要：Redis 缓存、同 key 单机内合并、单次 Ollama 调用、并行解析兜底；无法解析时 HTTP 403，不返回占位 JSON。
 */
@Service
public class ChapterSplitService {

	private final ChapterSplitProperties chapterSplitProperties;
	private final ChapterSplitPromptLoader promptLoader;
	private final ChapterSplitRecoveryOrchestrator recoveryOrchestrator;
	private final ChapterSplitResultRedisCache resultRedisCache;
	private final ChapterSplitOllamaChatClient chapterSplitOllamaChatClient;

	private final ConcurrentHashMap<String, Object> locksByCacheKey = new ConcurrentHashMap<>();

	public ChapterSplitService(
			ChapterSplitProperties chapterSplitProperties,
			ChapterSplitPromptLoader promptLoader,
			ChapterSplitRecoveryOrchestrator recoveryOrchestrator,
			ChapterSplitResultRedisCache resultRedisCache,
			ChapterSplitOllamaChatClient chapterSplitOllamaChatClient) {
		this.chapterSplitProperties = chapterSplitProperties;
		this.promptLoader = promptLoader;
		this.recoveryOrchestrator = recoveryOrchestrator;
		this.resultRedisCache = resultRedisCache;
		this.chapterSplitOllamaChatClient = chapterSplitOllamaChatClient;
	}

	/**
	 * 对正文做结构化摘要（七键 JSON）；模型输出经工程化解析仍非约定 JSON 时返回 {@link ChapterSplitOutcome#refused}。
	 *
	 * @param useRedisCache 为 true 时先读 Redis，命中则不调 Ollama；为 false 时跳过读缓存（成功仍会写回）
	 */
	public ChapterSplitOutcome splitChapter(String text, boolean useRedisCache) {
		String normalized = text == null ? "" : text.strip();
		int len = normalized.length();
		int min = chapterSplitProperties.getMinChars();
		int max = chapterSplitProperties.getMaxChars();
		if (len == 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "正文不能为空");
		}
		if (len < min) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"正文过短，调用模型前至少需 " + min + " 个字符（当前: " + len + "）");
		}
		if (len > max) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"正文过长，最多 " + max + " 个字符（当前: " + len + "）");
		}

		ChapterSplitConsoleTrace.section("参数校验");
		ChapterSplitConsoleTrace.kv("strip 后正文长度", len);
		ChapterSplitConsoleTrace.kv("minChars / maxChars（配置）", min + " / " + max);
		ChapterSplitConsoleTrace.kv("readRedisCache（是否读 Redis 缓存；与请求 isRegenerate 相反）", useRedisCache);

		String cacheKey = resultRedisCache.buildCacheKey(normalized);
		ChapterSplitConsoleTrace.section("缓存键");
		ChapterSplitConsoleTrace.line("fullKey: " + cacheKey);

		Object lock = locksByCacheKey.computeIfAbsent(cacheKey, k -> new Object());
		synchronized (lock) {
			try {
				Optional<ChapterSplitResolution> cached = useRedisCache ? resultRedisCache.getCached(cacheKey) : Optional.empty();
				if (!useRedisCache) {
					ChapterSplitConsoleTrace.section("Redis");
					ChapterSplitConsoleTrace.line("readRedisCache=false（请求 isRegenerate=true）：跳过 GET，不命中旧缓存");
				}
				else if (cached.isEmpty()) {
					ChapterSplitConsoleTrace.section("Redis");
					ChapterSplitConsoleTrace.line("GET 无命中（将调 Ollama）");
				}
				if (cached.isPresent()) {
					ChapterSplitConsoleTrace.section("分支结束");
					ChapterSplitConsoleTrace.line("直接返回缓存，不调用 Ollama");
					ChapterSplitConsoleTrace.kv("time", cached.get().result().time());
					return ChapterSplitOutcome.ok(cached.get());
				}

				ChapterSplitConsoleTrace.section("Redis 未命中 → 单次 Ollama");
				ChapterSplitConsoleTrace.line("随后仅走工程化解析（无第二次模型调用）");

				String system = promptLoader.systemPromptText();
				List<Map<String, String>> firstMessages = List.of(
						Map.of("role", "system", "content", system),
						Map.of("role", "user", "content", normalized));

				ChapterSplitOllamaRoundtrip ollama = chapterSplitOllamaChatClient.chat(firstMessages);
				String rawForParse = ollama.mergedForParse();
				ChapterSplitConsoleTrace.section("送入解析编排的文本");
				ChapterSplitConsoleTrace.kv("合并后长度（thinking+content 或仅 content）", rawForParse.length());
				ChapterSplitConsoleTrace.line("预览:\n" + previewMultiline(rawForParse));

				Optional<ChapterSplitResolution> resolved = recoveryOrchestrator.resolve(rawForParse);

				if (resolved.isEmpty()) {
					ChapterSplitConsoleTrace.section("工程化解析失败 → HTTP 403");
					ChapterSplitConsoleTrace.line("不发第二轮模型；403 原因：正文不是「单行七键 JSON」（与换行符数量无关，而是未出现可解析的 JSON 对象）");
					return ChapterSplitOutcome.refused(
							"模型输出无法解析为约定的单一 JSON 对象（请确认 think=false、且模型仅输出一行 JSON，勿续写正文）");
				}

				ChapterSplitResolution out = resolved.get();
				ChapterSplitConsoleTrace.section("写 Redis");
				ChapterSplitConsoleTrace.kv("recovery", out.recovery().name());
				ChapterSplitConsoleTrace.kv("ttl", chapterSplitProperties.getCacheTtl());
				resultRedisCache.put(cacheKey, out.result());
				ChapterSplitConsoleTrace.section("摘要结束");
				ChapterSplitConsoleTrace.kv("recovery", out.recovery().name());
				ChapterSplitConsoleTrace.kv("time", out.result().time());
				return ChapterSplitOutcome.ok(out);
			}
			finally {
				locksByCacheKey.remove(cacheKey, lock);
			}
		}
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
