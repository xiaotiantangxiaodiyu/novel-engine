package com.github.wangjun.novelwriter.client;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** 经 Nacos 发现调用 novel-reader 的只读接口（联调 OpenFeign + LoadBalancer）。 */
@FeignClient(name = "novel-reader", contextId = "novelReaderChat", path = "/api")
public interface NovelReaderChatClient {

	@GetMapping("/chat/model")
	Map<String, String> chatModel();
}
