package com.github.wangjun.novelcompressor.split.parse;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ChapterSplitJsonSanitizerTest {

	@Test
	void balancedExtractFindsInnerObject() {
		String s = "noise {\"k\":1} trailer";
		assertEquals("{\"k\":1}", ChapterSplitJsonSanitizer.extractBalancedObject(s).orElse(""));
	}

	@Test
	void trailingCommaRemoved() {
		String in = "{\"a\":1,}";
		String out = ChapterSplitJsonSanitizer.removeTrailingCommas(in);
		assertEquals("{\"a\":1}", out);
	}
}
