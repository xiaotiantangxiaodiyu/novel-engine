package com.github.wangjun.novelcompressor.split.support;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.github.wangjun.novelcompressor.config.ChapterSplitProperties;

/**
 * 从 classpath（或可配置 Resource 路径）加载系统提示词，便于与代码分离、版本化与审阅。
 */
@Component
public class ChapterSplitPromptLoader {

	private final ResourceLoader resourceLoader;
	private final ChapterSplitProperties properties;

	/** 避免每次请求读盘：路径不变时复用内存中的 UTF-8 文本 */
	private volatile String cached;
	private volatile String cachedLocation;

	public ChapterSplitPromptLoader(ResourceLoader resourceLoader, ChapterSplitProperties properties) {
		this.resourceLoader = resourceLoader;
		this.properties = properties;
	}

	/**
	 * 返回当前应使用的系统提示词全文（UTF-8）。
	 */
	public synchronized String systemPromptText() {
		String loc = properties.getPromptLocation();
		if (cached != null && loc.equals(cachedLocation)) {
			return cached;
		}
		Resource resource = resourceLoader.getResource(loc);
		if (!resource.exists()) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "提示词资源不存在: " + loc);
		}
		try {
			cached = resource.getContentAsString(StandardCharsets.UTF_8).strip();
			cachedLocation = loc;
			return cached;
		}
		catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "读取提示词失败: " + loc, e);
		}
	}
}
