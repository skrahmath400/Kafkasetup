package com.kafkaworking.project.service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.kafkaworking.project.dto.UserActivity;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final ThroughputMonitor monitor;

    @KafkaListener(topics = "${app.kafka.order-notification-topic}", groupId = "notification-service-group", concurrency = "${app.kafka.consumer-concurrency}")
    public void sendNotification(UserActivity activity) {
        monitor.increment();
        log.info("Notifying user {}: {}", activity.getUserId(), activity.getAction());
    }

    /** Consumes what POST /api/v1/kafka/publish produces. */
    @KafkaListener(topics = "${app.kafka.order-topic-name}", groupId = "activity-log-group")
    public void logActivity(UserActivity activity) {
        monitor.increment();
        log.info("User activity from {}: {}", activity.getUserId(), activity.getAction());
    }
}
