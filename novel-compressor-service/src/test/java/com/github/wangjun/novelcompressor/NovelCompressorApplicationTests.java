package com.github.wangjun.novelcompressor;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.cloud.nacos.discovery.enabled=false",
		"spring.cloud.nacos.config.enabled=false",
		"spring.cloud.sentinel.enabled=false"
})
class NovelCompressorApplicationTests {

	@Test
	void contextLoads() {
	}
}
