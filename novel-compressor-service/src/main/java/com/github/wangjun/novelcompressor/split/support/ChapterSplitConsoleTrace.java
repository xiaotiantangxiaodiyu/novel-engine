package com.github.wangjun.novelcompressor.split.support;

/**
 * 文本摘要：在 IDE「运行」控制台直接打印节点（不经 Logback 格式化），便于对照输入输出。
 */
public final class ChapterSplitConsoleTrace {

	private static final Object LOCK = new Object();

	private ChapterSplitConsoleTrace() {
	}

	public static void section(String title) {
		synchronized (LOCK) {
			System.out.println();
			System.out.println("======== text-summary :: " + title + " ========");
			System.out.flush();
		}
	}

	public static void line(String message) {
		synchronized (LOCK) {
			System.out.println(message);
			System.out.flush();
		}
	}

	public static void kv(String key, Object value) {
		line(key + ": " + (value == null ? "(null)" : value));
	}

	public static void err(String message) {
		synchronized (LOCK) {
			System.err.println("[text-summary] " + message);
			System.err.flush();
		}
	}

	public static void err(String message, Throwable t) {
		synchronized (LOCK) {
			System.err.println("[text-summary] " + message);
			if (t != null) {
				t.printStackTrace(System.err);
			}
			System.err.flush();
		}
	}
}
