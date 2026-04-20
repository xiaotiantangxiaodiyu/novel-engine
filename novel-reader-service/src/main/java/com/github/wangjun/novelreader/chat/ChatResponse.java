package com.github.wangjun.novelreader.chat;

/**
 * 单次聊天响应。
 *
 * @param reply 模型生成的助手回复正文
 */
public record ChatResponse(String reply) {
}
