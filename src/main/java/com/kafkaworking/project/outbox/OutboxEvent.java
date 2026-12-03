package com.kafkaworking.project.outbox;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

/** An event waiting to be sent to Kafka, saved in the same transaction as the change it describes. */
@Entity
@Table(schema = "testing", name = "test_outbox", indexes = @Index(columnList = "publishedAt, id"))
@Data
@NoArgsConstructor
public class OutboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String topic;
    private String eventKey;
    private String payloadType;
    @Column(length = 4000)
    private String payload;
    private Instant createdAt;
    private Instant publishedAt;
}
