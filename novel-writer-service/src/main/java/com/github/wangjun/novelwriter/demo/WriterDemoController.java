package com.github.wangjun.novelwriter.demo;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.github.wangjun.novelwriter.client.NovelReaderChatClient;

/** 联调入口：经 OpenFeign 访问 novel-reader，验证注册发现与负载均衡。 */
@RestController
@RequestMapping("/api/writer")
public class WriterDemoController {

	private final NovelReaderChatClient novelReaderChatClient;

	public WriterDemoController(NovelReaderChatClient novelReaderChatClient) {
		this.novelReaderChatClient = novelReaderChatClient;
	}

	@GetMapping("/demo/reader-model")
	public Map<String, String> readerModel() {
		return novelReaderChatClient.chatModel();
	}
}
