package com.kafkaworking.project.outbox;

import java.time.Instant;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class Outbox {

    private final OutboxRepository repository;
    private final ObjectMapper objectMapper;

    /** Fails without a transaction, because then the change and the event would not be atomic. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void add(String topic, Object key, Object event) {
        OutboxEvent row = new OutboxEvent();
        row.setTopic(topic);
        row.setEventKey(String.valueOf(key));
        row.setPayloadType(event.getClass().getName());
        row.setPayload(objectMapper.writeValueAsString(event));
        row.setCreatedAt(Instant.now());
        repository.save(row);
    }
}
