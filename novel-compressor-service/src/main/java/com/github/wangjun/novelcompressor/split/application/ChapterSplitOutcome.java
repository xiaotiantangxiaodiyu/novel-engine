package com.github.wangjun.novelcompressor.split.application;

import com.github.wangjun.novelcompressor.split.model.ChapterSplitResolution;

/**
 * 文本摘要一次处理的结果：成功带 {@link ChapterSplitResolution}；失败带原因（HTTP 403 时返回给客户端）。
 */
public record ChapterSplitOutcome(boolean success, ChapterSplitResolution resolution, String refuseReason) {

	public static ChapterSplitOutcome ok(ChapterSplitResolution resolution) {
		return new ChapterSplitOutcome(true, resolution, null);
	}

	public static ChapterSplitOutcome refused(String refuseReason) {
		return new ChapterSplitOutcome(false, null, refuseReason);
	}
}
