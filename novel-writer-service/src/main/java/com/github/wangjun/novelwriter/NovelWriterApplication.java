package com.github.wangjun.novelwriter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients(basePackages = "com.github.wangjun.novelwriter.client")
public class NovelWriterApplication {

	public static void main(String[] args) {
		SpringApplication.run(NovelWriterApplication.class, args);
	}
}
