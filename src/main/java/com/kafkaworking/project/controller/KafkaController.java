package com.kafkaworking.project.controller;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kafkaworking.project.dto.UserActivity;
import com.kafkaworking.project.service.KafkaService;

@RestController
@RequestMapping("/api/v1/kafka")
public class KafkaController {

	@Autowired
	private KafkaService producerService;

	@PostMapping("/publish")
	public String publish(@RequestBody UserActivity activity) {
		// Set a timestamp if not provided
		if (activity.getTimestamp() == null) {
			activity.setTimestamp(LocalDateTime.now().toString());
		}

		producerService.sendActivity(activity);
		return "User Activity sent to Amazon-style Topic successfully!";
	}
}