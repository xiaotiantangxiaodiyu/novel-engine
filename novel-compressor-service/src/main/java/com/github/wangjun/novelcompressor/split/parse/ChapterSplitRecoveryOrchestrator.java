package com.github.wangjun.novelcompressor.split.parse;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitRecovery;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitResolution;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitResult;
import com.github.wangjun.novelcompressor.split.support.ChapterSplitConsoleTrace;

/**
 * 单次模型返回后的工程化阶段：并行尝试多种「轻量、无额外 IO」的截取与解析组合，
 * 按 {@link ChapterSplitRecovery#weight()} 取最优；超时后未完成的分支自动放弃。
 */
@Component
public class ChapterSplitRecoveryOrchestrator {

	/** 仅本地字符串处理并行等待上限，避免拖长整体 RT */
	private static final Duration PARALLEL_DEADLINE = Duration.ofMillis(400);

	private final ObjectMapper objectMapper;

	public ChapterSplitRecoveryOrchestrator(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	/** @param raw 模型 message.content 原文 */
	public Optional<ChapterSplitResolution> resolve(String raw) {
		if (raw == null || raw.isBlank()) {
			ChapterSplitConsoleTrace.section("解析编排");
			ChapterSplitConsoleTrace.line("输入为空或全空白，跳过");
			return Optional.empty();
		}
		ChapterSplitConsoleTrace.section("解析编排（工程化，无模型）");
		ChapterSplitConsoleTrace.kv("原始 content 长度", raw.length());
		ChapterSplitConsoleTrace.line("并行尝试：STRICT_BRACE / UNICODE_NORM / BALANCED_BRACE / TEXT_REPAIR / COERCE_STRINGS");
		String stripped = ChapterSplitJsonSanitizer.stripBomAndFence(raw);
		List<Supplier<Optional<ChapterSplitResolution>>> tasks = new ArrayList<>();
		tasks.add(() -> tryPipeline(stripped, false, false, false, ChapterSplitRecovery.STRICT_BRACE));
		tasks.add(() -> tryPipeline(ChapterSplitJsonSanitizer.unicodeNormalize(stripped), false, false, false,
				ChapterSplitRecovery.UNICODE_NORM));
		tasks.add(() -> tryPipeline(stripped, true, false, false, ChapterSplitRecovery.BALANCED_BRACE));
		tasks.add(() -> tryPipeline(stripped, true, true, false, ChapterSplitRecovery.TEXT_REPAIR));
		tasks.add(() -> tryPipeline(stripped, true, true, true, ChapterSplitRecovery.COERCE_STRINGS));

		List<CompletableFuture<Optional<ChapterSplitResolution>>> futures = tasks.stream()
				.map(s -> CompletableFuture.supplyAsync(s, ForkJoinPool.commonPool()))
				.toList();
		try {
			CompletableFuture<?>[] arr = futures.toArray(CompletableFuture[]::new);
			CompletableFuture.allOf(arr).get(PARALLEL_DEADLINE.toMillis(), TimeUnit.MILLISECONDS);
		}
		catch (Exception e) {
			ChapterSplitConsoleTrace.line("(解析编排) 并行等待结束: " + e);
			futures.forEach(f -> f.cancel(true));
		}
		Optional<ChapterSplitResolution> best = futures.stream()
				.map(f -> f.isDone() && !f.isCompletedExceptionally()
						? f.getNow(Optional.<ChapterSplitResolution>empty())
						: Optional.<ChapterSplitResolution>empty())
				.flatMap(Optional::stream)
				.min(Comparator.comparingInt((ChapterSplitResolution r) -> r.recovery().weight()));
		if (best.isPresent()) {
			ChapterSplitResolution r = best.get();
			ChapterSplitConsoleTrace.line("解析成功 → recovery=" + r.recovery().name() + ", weight=" + r.recovery().weight());
		}
		else {
			ChapterSplitConsoleTrace.line("解析失败 → 所有路径均未得到合法 ChapterSplitResult");
		}
		return best;
	}

	private Optional<ChapterSplitResolution> tryPipeline(
			String base,
			boolean balancedExtract,
			boolean trailingCommaFix,
			boolean coerce,
			ChapterSplitRecovery recoveryIfSuccess) {
		Optional<String> extracted = balancedExtract
				? ChapterSplitJsonSanitizer.extractBalancedObject(base)
				: ChapterSplitJsonSanitizer.extractOuterBraces(base);
		if (extracted.isEmpty()) {
			return Optional.empty();
		}
		String json = extracted.get();
		if (trailingCommaFix) {
			json = ChapterSplitJsonSanitizer.removeTrailingCommas(json);
		}
		Optional<ChapterSplitResult> parsed = coerce
				? ChapterSplitJsonParser.tryParseCoerced(json, objectMapper)
				: ChapterSplitJsonParser.tryParseStrict(json, objectMapper);
		return parsed.map(r -> new ChapterSplitResolution(r, recoveryIfSuccess));
	}
}
