package com.kafkaworking.project.controller;

import java.time.LocalDateTime;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kafkaworking.project.dto.UserActivity;
import com.kafkaworking.project.service.KafkaService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/kafka")
@RequiredArgsConstructor
public class KafkaController {

    private final KafkaService producerService;

    @PostMapping("/publish")
    public String publish(@RequestBody UserActivity activity) {
        if (activity.getTimestamp() == null) {
            activity.setTimestamp(LocalDateTime.now().toString());
        }
        producerService.sendActivity(activity);
        return "User activity published";
    }
}
