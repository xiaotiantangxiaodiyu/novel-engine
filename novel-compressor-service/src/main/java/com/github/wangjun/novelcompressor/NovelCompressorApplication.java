package com.github.wangjun.novelcompressor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.github.wangjun.novelcompressor.config.ChapterSplitProperties;

@SpringBootApplication
@EnableConfigurationProperties(ChapterSplitProperties.class)
public class NovelCompressorApplication {

	public static void main(String[] args) {
		SpringApplication.run(NovelCompressorApplication.class, args);
	}
}
