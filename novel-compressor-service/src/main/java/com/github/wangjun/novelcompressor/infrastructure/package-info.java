/**
 * 基础设施层：与业务包 {@link com.github.wangjun.novelcompressor.split} 平级，封装 Redis、Ollama 等外部依赖，
 * 便于复用与单独调参（超时、重试）。
 */
package com.github.wangjun.novelcompressor.infrastructure;
