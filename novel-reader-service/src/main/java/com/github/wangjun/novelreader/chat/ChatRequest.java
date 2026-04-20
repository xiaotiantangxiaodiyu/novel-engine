package com.github.wangjun.novelreader.chat;

import jakarta.validation.constraints.NotBlank;

/**
 * 单次聊天请求。
 *
 * @param message 发给模型的用户正文，不可为空串或纯空白
 */
public record ChatRequest(@NotBlank String message) {
}
