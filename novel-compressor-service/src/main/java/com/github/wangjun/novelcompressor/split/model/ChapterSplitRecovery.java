package com.github.wangjun.novelcompressor.split.model;

/**
 * 文本摘要结果来源：数值越小表示越接近模型「理想严格输出」，便于并行择优。
 */
public enum ChapterSplitRecovery {

	/** 命中 Redis，未再次推理 */
	CACHED(0),

	/** 首轮模型输出，首末花括号截取 + 严格解析即成功 */
	STRICT_BRACE(1),

	/** 花括号平衡截取后严格解析成功 */
	BALANCED_BRACE(2),

	/** Unicode 规范化后再走截取解析 */
	UNICODE_NORM(3),

	/** 去除尾随逗号等轻量修复后解析成功 */
	TEXT_REPAIR(4),

	/** 允许非字符串 JSON 标量强制转字符串后满足契约 */
	COERCE_STRINGS(5),

	/**
	 * 历史：第二轮模型修正输出。当前流程已改为「单次模型调用」，工程化解析不再产生此值；保留枚举以免客户端解析头时崩。
	 */
	MODEL_RETRY(6),

	/**
	 * 历史：合成兜底（HTTP 200 + 占位七键）。当前流程解析失败改为 HTTP 403，本值不再出现在成功响应头；保留枚举以免客户端枚举解析崩。
	 */
	SYNTHETIC(99);

	private final int weight;

	ChapterSplitRecovery(int weight) {
		this.weight = weight;
	}

	public int weight() {
		return weight;
	}
}
