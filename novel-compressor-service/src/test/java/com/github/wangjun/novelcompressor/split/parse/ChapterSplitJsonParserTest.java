package com.github.wangjun.novelcompressor.split.parse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.wangjun.novelcompressor.split.model.ChapterSplitResult;

class ChapterSplitJsonParserTest {

	private final ObjectMapper mapper = new ObjectMapper();

	@Test
	void extractStripsMarkdownFence() {
		String raw = "```json\n{\"time\":\"a\",\"place\":\"b\",\"characters\":\"c\",\"event\":\"d\",\"coreClue\":\"e\",\"foreshadowing\":\"f\",\"interaction\":\"g\"}\n```";
		String json = ChapterSplitJsonParser.extractJsonObject(raw);
		ChapterSplitResult r = ChapterSplitJsonParser.parse(json, mapper);
		assertEquals("a", r.time());
		assertEquals("g", r.interaction());
	}

	@Test
	void rejectsMissingKey() {
		String json = "{\"time\":\"x\"}";
		ResponseStatusException ex = assertThrows(
				ResponseStatusException.class,
				() -> ChapterSplitJsonParser.parse(json, mapper));
		assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatusCode());
	}

	@Test
	void tryParseCoercedAcceptsNumber() {
		String json = "{\"time\":1,\"place\":\"b\",\"characters\":\"c\",\"event\":\"d\",\"coreClue\":\"e\",\"foreshadowing\":\"f\",\"interaction\":\"g\"}";
		assertTrue(ChapterSplitJsonParser.tryParseCoerced(json, mapper).isPresent());
	}
}
