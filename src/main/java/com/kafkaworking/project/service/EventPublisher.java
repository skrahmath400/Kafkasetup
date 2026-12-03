package com.kafkaworking.project.service;

import java.util.concurrent.TimeUnit;

import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Sends an event and waits for the broker to confirm it. A failed send throws, so the
 * listener that called it is retried instead of silently losing the event.
 */
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final KafkaTemplate<Object, Object> kafkaTemplate;

    public void publish(String topic, Object key, Object event) {
        try {
            kafkaTemplate.send(topic, String.valueOf(key), event).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new KafkaException("Interrupted while publishing to " + topic, e);
        } catch (Exception e) {
            throw new KafkaException("Could not publish to " + topic, e);
        }
    }
}
