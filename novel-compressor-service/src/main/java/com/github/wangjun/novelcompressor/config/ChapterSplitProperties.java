package com.github.wangjun.novelcompressor.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 文本摘要：调用模型前的字数上下限、Redis 键前缀、提示词与缓存 TTL、Ollama 采样与长度选项。
 * <p>
 * {@link #minChars} 用于拒绝过短正文（避免无意义调用）；{@link #maxChars} 为硬上限（当前默认 15000）。
 * 修改 {@code prompts/chapter-split-system.txt} 后请提高 {@link #promptVersion()}，避免命中旧缓存。
 * 字数校验见 {@link com.github.wangjun.novelcompressor.split.application.ChapterSplitService}。
 */
@ConfigurationProperties(prefix = "app.chapter-split")
public class ChapterSplitProperties {

	/** Redis 键前缀，须含业务命名空间避免与其它服务冲突 */
	private String redisKeyPrefix = "compressor:textSummary:v1:";

	/** 与提示词内容绑定；提示词变更时递增以使缓存失效 */
	private int promptVersion = 6;

	/** Spring Resource 位置，默认 classpath 下 prompts 文件 */
	private String promptLocation = "classpath:prompts/chapter-split-system.txt";

	/** 低于此长度不调用模型（与「至少 1 字」的传输层语义区分，防过短离谱请求） */
	private int minChars = 200;

	/** 单段正文最大字符数（默认 15000） */
	private int maxChars = 15000;

	/** Redis 缓存存活时间 */
	private Duration cacheTtl = Duration.ofHours(24);

	/**
	 * 是否在调用 Ollama /api/chat 时附带 {@code format} JSON Schema（七键、值均为 string、无额外键）。
	 * 需较新版本 Ollama；若报错可改为 false，仅依赖提示词与工程化解析。
	 */
	private boolean useOllamaStructuredFormat = true;

	/**
	 * 文本摘要调用 Ollama 时，遇 {@link org.springframework.web.client.RestClientException}（超时、连接重置等）的最大重试次数（不含首次）。
	 * 0 表示不重试；不改变 4xx/5xx 业务语义，仅提高瞬时故障下的成功率。
	 */
	private int ollamaMaxRetriesOnNetwork = 2;

	/** 重试退避基数（毫秒），实际等待约 base * (attempt+1) */
	private long ollamaRetryBaseDelayMs = 400L;

	/**
	 * Ollama {@code /api/chat} 的 {@code options.temperature}；偏低更稳、随机性更小（仅 compressor 文本摘要）。
	 */
	private double ollamaTemperature = 0.2d;

	/**
	 * Ollama {@code options.top_p}；与 {@link #ollamaTemperature} 配合收窄采样（仅 compressor 文本摘要）。
	 */
	private double ollamaTopP = 0.9d;

	/**
	 * Ollama {@code options.top_k}；为 {@code null} 时不写入请求，沿用 Ollama 默认。
	 */
	private Integer ollamaTopK = null;

	/**
	 * Ollama {@code options.num_predict}；限制单次生成 token 上限，七键 JSON 场景默认 1024（仅 compressor 文本摘要）。
	 */
	private int ollamaNumPredict = 1024;

	/**
	 * Ollama {@code options.seed}；为 {@code null} 时不写入请求；固定值便于复现同输入输出。
	 */
	private Long ollamaSeed = null;

	public String getRedisKeyPrefix() {
		return redisKeyPrefix;
	}

	public void setRedisKeyPrefix(String redisKeyPrefix) {
		this.redisKeyPrefix = redisKeyPrefix;
	}

	public int getPromptVersion() {
		return promptVersion;
	}

	public void setPromptVersion(int promptVersion) {
		this.promptVersion = promptVersion;
	}

	public String getPromptLocation() {
		return promptLocation;
	}

	public void setPromptLocation(String promptLocation) {
		this.promptLocation = promptLocation;
	}

	public int getMinChars() {
		return minChars;
	}

	public void setMinChars(int minChars) {
		this.minChars = minChars;
	}

	public int getMaxChars() {
		return maxChars;
	}

	public void setMaxChars(int maxChars) {
		this.maxChars = maxChars;
	}

	public Duration getCacheTtl() {
		return cacheTtl;
	}

	public void setCacheTtl(Duration cacheTtl) {
		this.cacheTtl = cacheTtl;
	}

	public boolean isUseOllamaStructuredFormat() {
		return useOllamaStructuredFormat;
	}

	public void setUseOllamaStructuredFormat(boolean useOllamaStructuredFormat) {
		this.useOllamaStructuredFormat = useOllamaStructuredFormat;
	}

	public int getOllamaMaxRetriesOnNetwork() {
		return ollamaMaxRetriesOnNetwork;
	}

	public void setOllamaMaxRetriesOnNetwork(int ollamaMaxRetriesOnNetwork) {
		this.ollamaMaxRetriesOnNetwork = ollamaMaxRetriesOnNetwork;
	}

	public long getOllamaRetryBaseDelayMs() {
		return ollamaRetryBaseDelayMs;
	}

	public void setOllamaRetryBaseDelayMs(long ollamaRetryBaseDelayMs) {
		this.ollamaRetryBaseDelayMs = ollamaRetryBaseDelayMs;
	}

	public double getOllamaTemperature() {
		return ollamaTemperature;
	}

	public void setOllamaTemperature(double ollamaTemperature) {
		this.ollamaTemperature = ollamaTemperature;
	}

	public double getOllamaTopP() {
		return ollamaTopP;
	}

	public void setOllamaTopP(double ollamaTopP) {
		this.ollamaTopP = ollamaTopP;
	}

	public Integer getOllamaTopK() {
		return ollamaTopK;
	}

	public void setOllamaTopK(Integer ollamaTopK) {
		this.ollamaTopK = ollamaTopK;
	}

	public int getOllamaNumPredict() {
		return ollamaNumPredict;
	}

	public void setOllamaNumPredict(int ollamaNumPredict) {
		this.ollamaNumPredict = ollamaNumPredict;
	}

	public Long getOllamaSeed() {
		return ollamaSeed;
	}

	public void setOllamaSeed(Long ollamaSeed) {
		this.ollamaSeed = ollamaSeed;
	}
}
