package com.sentinelshare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SentinelshareApplication {

	public static void main(String[] args) {
		SpringApplication.run(SentinelshareApplication.class, args);
	}

}