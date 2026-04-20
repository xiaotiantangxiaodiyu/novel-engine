package com.github.wangjun.novelcompressor.split.api;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitResult;

/**
 * 文本摘要接口统一响应：{@code code==200} 且 {@code msg} 为 {@code success} 表示成功，七键结果在 {@link #data()}；失败时 {@code code} 与 HTTP 状态一致，{@link #data()} 为 {@code null}。
 */
@JsonPropertyOrder({ "code", "msg", "data" })
public record TextSummaryApiResponse(int code, String msg, ChapterSplitResult data) {

	public static TextSummaryApiResponse ok(ChapterSplitResult data) {
		return new TextSummaryApiResponse(200, "success", data);
	}

	public static TextSummaryApiResponse fail(int code, String msg) {
		return new TextSummaryApiResponse(code, msg, null);
	}
}
