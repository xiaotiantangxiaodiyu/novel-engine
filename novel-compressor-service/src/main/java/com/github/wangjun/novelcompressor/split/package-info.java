/**
 * 文本摘要（对外 HTTP {@code /api/text-summary}；包名 {@code split}、配置前缀 {@code app.chapter-split} 为历史兼容）模块根包。
 * <p>
 * 分层子包：
 * <ul>
 *   <li>{@link com.github.wangjun.novelcompressor.split.api} — HTTP 接入与请求体（成功响应为 {@code code/msg/data}）</li>
 *   <li>{@link com.github.wangjun.novelcompressor.split.application} — 应用服务与用例结果</li>
 *   <li>{@link com.github.wangjun.novelcompressor.split.model} — 领域模型（七键结果、恢复路径等）</li>
 *   <li>{@link com.github.wangjun.novelcompressor.split.parse} — 模型输出解析与 Ollama Schema</li>
 *   <li>{@link com.github.wangjun.novelcompressor.split.support} — 提示词加载、控制台追踪</li>
 * </ul>
 * 与 {@code split} 平级的 {@code com.github.wangjun.novelcompressor.infrastructure} 提供 Redis / Ollama 客户端封装。
 */
package com.github.wangjun.novelcompressor.split;
