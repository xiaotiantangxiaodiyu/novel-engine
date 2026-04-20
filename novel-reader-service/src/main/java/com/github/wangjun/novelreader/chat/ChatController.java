package com.github.wangjun.novelreader.chat;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
@Validated
public class ChatController {

	private final OllamaChatService ollamaChatService;

	public ChatController(OllamaChatService ollamaChatService) {
		this.ollamaChatService = ollamaChatService;
	}

	@PostMapping("/chat")
	public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
		String reply = ollamaChatService.complete(request.message().trim());
		return new ChatResponse(reply);
	}
}
