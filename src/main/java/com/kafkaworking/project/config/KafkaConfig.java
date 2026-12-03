package com.kafkaworking.project.config;

import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    @Value("${app.kafka.order-partitions}")
    private int partitions;

    @Bean
    public NewTopics applicationTopics(
            @Value("${app.kafka.order-topic-name}") String activity,
            @Value("${app.kafka.order-placed-topic}") String placed,
            @Value("${app.kafka.order-paid-topic}") String paid,
            @Value("${app.kafka.order-reserved-topic}") String reserved,
            @Value("${app.kafka.order-failed-topic}") String failed,
            @Value("${app.kafka.order-awaiting-payment-topic}") String awaitingPayment,
            @Value("${app.kafka.order-notification-topic}") String notification) {
        return new NewTopics(topic(activity), topic(placed), topic(paid), topic(reserved),
                topic(failed), topic(awaitingPayment), topic(notification));
    }

    private NewTopic topic(String name) {
        return TopicBuilder.name(name).partitions(partitions).replicas(1).build();
    }

    /** Retries 3 times, 2 seconds apart, then publishes the message to the dead-letter topic. */
    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template,
            ProducerFactory<Object, Object> producerFactory) {
        // Messages that could not be deserialized are still raw bytes and must be written unchanged
        KafkaTemplate<String, byte[]> bytesTemplate = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                producerFactory.getConfigurationProperties(), new StringSerializer(), new ByteArraySerializer()));

        Map<Class<?>, KafkaOperations<?, ?>> templates = new LinkedHashMap<>();
        templates.put(byte[].class, bytesTemplate);
        templates.put(Object.class, template);

        return new DefaultErrorHandler(new DeadLetterPublishingRecoverer(templates), new FixedBackOff(2000L, 3));
    }
}
