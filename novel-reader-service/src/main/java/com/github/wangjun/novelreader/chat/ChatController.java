package com.github.wangjun.novelreader.chat;

import java.util.Map;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/** 聊天与模型名查询的 REST 入口。 */
@RestController
@RequestMapping("/api")
@Validated
public class ChatController {

	private final OllamaChatService ollamaChatService;

	public ChatController(OllamaChatService ollamaChatService) {
		this.ollamaChatService = ollamaChatService;
	}

	/** 提交用户消息，返回模型生成的一条完整回复。 */
	@PostMapping("/chat")
	public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
		String reply = ollamaChatService.complete(request.message().trim());
		return new ChatResponse(reply);
	}

	/** 返回当前进程实际使用的 Ollama 模型名（与发往 Ollama 的 model 一致）。 */
	@GetMapping("/chat/model")
	public Map<String, String> chatModel() {
		return Map.of("model", ollamaChatService.getModel());
	}
}
