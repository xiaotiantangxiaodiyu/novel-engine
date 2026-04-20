package com.github.wangjun.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Spring Cloud Gateway 入口：路由经 Nacos 服务发现（lb://）转发至下游。 */
@SpringBootApplication
public class NovelGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(NovelGatewayApplication.class, args);
	}
}
