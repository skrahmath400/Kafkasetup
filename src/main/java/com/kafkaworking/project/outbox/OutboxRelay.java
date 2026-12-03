package com.kafkaworking.project.outbox;

import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kafkaworking.project.service.EventPublisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

/**
 * Sends waiting events in the order they were saved. An event is marked only after Kafka confirms
 * it, so it can be sent twice but is not lost: consumers must tolerate duplicates.
 * Run one instance only; several would send the same rows.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxRepository repository;
    private final EventPublisher publisher;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelayString = "${app.outbox.delay-ms}")
    public void publishWaiting() {
        for (OutboxEvent row : repository.findTop100ByPublishedAtIsNullOrderById()) {
            try {
                Object event = objectMapper.readValue(row.getPayload(), Class.forName(row.getPayloadType()));
                publisher.publish(row.getTopic(), row.getEventKey(), event);
            } catch (Exception e) {
                // Stop here to keep the order; the next run tries again
                log.warn("Outbox event {} not sent yet: {}", row.getId(), e.getMessage());
                return;
            }
            row.setPublishedAt(Instant.now());
            repository.save(row);
        }
    }
}
