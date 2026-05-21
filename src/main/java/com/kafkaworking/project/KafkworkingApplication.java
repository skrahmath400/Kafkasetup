package com.kafkaworking.project;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class KafkworkingApplication {

	public static void main(String[] args) {
		SpringApplication.run(KafkworkingApplication.class, args);
	}

}

