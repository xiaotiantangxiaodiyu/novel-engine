package com.github.wangjun.novelcompressor.split.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.github.wangjun.novelcompressor.split.application.ChapterSplitOutcome;
import com.github.wangjun.novelcompressor.split.application.ChapterSplitService;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitResolution;
import com.github.wangjun.novelcompressor.split.support.ChapterSplitConsoleTrace;

import jakarta.validation.Valid;

/**
 * 文本摘要 HTTP 接口：成功时响应为 {@link TextSummaryApiResponse}{@code (code=200,msg="success",data=七键)}；
 * 失败时 HTTP 状态码与 {@code code} 一致，{@code data} 为 {@code null}。
 */
@RestController
@RequestMapping("/api")
@Validated
public class ChapterSplitController {

	private final ChapterSplitService chapterSplitService;

	public ChapterSplitController(ChapterSplitService chapterSplitService) {
		this.chapterSplitService = chapterSplitService;
	}

	/**
	 * 提交待摘要正文，返回七键结构化结果（包在 {@link TextSummaryApiResponse#data()}）。客户端建议使用 {@code Accept-Encoding: gzip}。
	 */
	/** 响应头：结果来源路径（缓存 / 各解析路径）；业务失败时见响应体 {@code code/msg} */
	public static final String HEADER_RECOVERY = "X-Text-Summary-Recovery";

	@PostMapping("/text-summary")
	public ResponseEntity<TextSummaryApiResponse> split(@Valid @RequestBody ChapterSplitRequest request) {
		String raw = request.text();
		int stripLen = raw == null ? 0 : raw.strip().length();
		boolean useRedisCache = !request.isRegenerateEffective();
		ChapterSplitConsoleTrace.section("HTTP 入口 POST /api/text-summary");
		ChapterSplitConsoleTrace.kv("strip 后长度", stripLen);
		ChapterSplitConsoleTrace.kv("isRegenerate", request.isRegenerateEffective());
		ChapterSplitOutcome outcome = chapterSplitService.splitChapter(raw, useRedisCache);
		if (outcome.success()) {
			ChapterSplitResolution resolution = outcome.resolution();
			ChapterSplitConsoleTrace.section("HTTP 出口 200");
			ChapterSplitConsoleTrace.kv("X-Text-Summary-Recovery", resolution.recovery().name());
			return ResponseEntity.ok()
					.header(HEADER_RECOVERY, resolution.recovery().name())
					.body(TextSummaryApiResponse.ok(resolution.result()));
		}
		ChapterSplitConsoleTrace.section("HTTP 出口 403");
		ChapterSplitConsoleTrace.line(outcome.refuseReason());
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(TextSummaryApiResponse.fail(HttpStatus.FORBIDDEN.value(), outcome.refuseReason()));
	}
}
