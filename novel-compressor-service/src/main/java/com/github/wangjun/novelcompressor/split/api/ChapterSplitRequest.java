package com.github.wangjun.novelcompressor.split.api;

import jakarta.validation.constraints.NotBlank;

import com.github.wangjun.novelcompressor.split.application.ChapterSplitService;

/**
 * 请求体：待摘要正文 + 是否强制重新生成；字数上下限由服务端配置校验（见 {@link ChapterSplitService}）。
 *
 * @param text          待摘要 UTF-8 正文（如小说章节）
 * @param isRegenerate  为 {@code true} 时不读 Redis、强制调模型重新生成（成功仍会写回缓存）；缺省或 {@code false} 则先查缓存
 */
public record ChapterSplitRequest(@NotBlank String text, Boolean isRegenerate) {

	public ChapterSplitRequest(String text) {
		this(text, null);
	}

	/** JSON 未传 isRegenerate 时视为 false（默认允许命中缓存） */
	public boolean isRegenerateEffective() {
		return Boolean.TRUE.equals(isRegenerate);
	}
}
