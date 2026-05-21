package com.kafkaworking.project.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import com.kafkaworking.project.dto.UserActivity;

@Service
public class NotificationService {

    @Autowired
    private ThroughputMonitor monitor;
     
    @KafkaListener(topics = "${app.kafka.order-notification-topic}", groupId = "notification-service-group", concurrency = "${app.kafka.consumer-concurrency}")
    public void sendNotification(UserActivity activity) {
        monitor.increment();
        System.out.println("[NOTIFICATION SERVICE] 📧 Processing user: " + activity.getUserId());
    }
}

