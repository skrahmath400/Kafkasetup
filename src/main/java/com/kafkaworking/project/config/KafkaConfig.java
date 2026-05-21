package com.kafkaworking.project.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    @Value("${app.kafka.order-placed-topic}")
    private String placedTopic;

    @Value("${app.kafka.order-approved-topic}")
    private String approvedTopic;

    @Value("${app.kafka.order-completed-topic}")
    private String completedTopic;

    @Value("${app.kafka.order-partitions}")
    private int partitions;

    @Bean
    public NewTopic placedTopic() {
        return TopicBuilder.name(placedTopic).partitions(partitions).replicas(1).build();
    }

    @Bean
    public NewTopic approvedTopic() {
        return TopicBuilder.name(approvedTopic).partitions(partitions).replicas(1).build();
    }

    @Bean
    public NewTopic completedTopic() {
        return TopicBuilder.name(completedTopic).partitions(partitions).replicas(1).build();
    }
 
    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> template) {
        // 1. Where to send the dead messages: The DLQ Recoverer
        // Spring automatically appends ".DLT" to the end of the original topic name.
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template);
        
        // 2. The Retry Policy: Wait 2000 milliseconds (2 sec) between retries, and try a maximum of 3 times.
        FixedBackOff backOff = new FixedBackOff(2000L, 3);
        
        // 3. Combine them into the Error Handler
        return new DefaultErrorHandler(recoverer, backOff);
    }
}
