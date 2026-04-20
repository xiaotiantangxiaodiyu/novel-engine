package com.github.wangjun.novelcompressor.split.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * 文本摘要七键结果：与提示词约定的七个英文字段一致；对外经 {@link com.github.wangjun.novelcompressor.split.api.TextSummaryApiResponse} 置于 {@code data} 字段。
 */
@JsonPropertyOrder({ "time", "place", "characters", "event", "coreClue", "foreshadowing", "interaction" })
public record ChapterSplitResult(
		String time,
		String place,
		String characters,
		String event,
		String coreClue,
		String foreshadowing,
		String interaction) {
}
