package com.github.wangjun.novelcompressor.split.model;

/**
 * 摘要结果与恢复路径，供控制器设置响应头与日志审计。
 */
public record ChapterSplitResolution(ChapterSplitResult result, ChapterSplitRecovery recovery) {
}
