package com.kafkaworking.project.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.kafkaworking.project.dto.UserActivity;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class KafkaService {

    private final EventPublisher publisher;

    @Value("${app.kafka.order-topic-name}")
    private String activityTopic;

    public void sendActivity(UserActivity activity) {
        // The user id is the key, so one user's events stay in order on one partition
        publisher.publish(activityTopic, activity.getUserId(), activity);
    }
}
