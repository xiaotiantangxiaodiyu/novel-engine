package com.github.wangjun.novelwriter;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"seata.enabled=false",
		"spring.cloud.nacos.discovery.enabled=false",
		"spring.cloud.nacos.config.enabled=false",
		"spring.cloud.sentinel.enabled=false"
})
class NovelWriterApplicationTests {

	@Test
	void contextLoads() {
	}
}
