package com.kafkaworking.project.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.kafkaworking.project.dto.UserActivity;

@Service
public class KafkaService {

	@Value("${app.kafka.order-topic-name}")
	private String orderTopic;

	// Notice the Types: Key is String, Value is our Object
	@Autowired
	private KafkaTemplate<String, UserActivity> kafkaTemplate;

	public void sendActivity(UserActivity activity) {
		// Topic Name, Key (for Partitioning), and the Object
		// Kafka handles the Hash(activity.getUserId()) % Partitions internally
		kafkaTemplate.send(orderTopic, activity.getUserId(), activity);

		System.out.println("Produced JSON event for User: " + activity.getUsername() + " to Partition Key: "
				+ activity.getUserId());
	}
}