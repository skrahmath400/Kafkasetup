package com.kafkaworking.project.service;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class ThroughputMonitor {

    private final AtomicInteger messageCount = new AtomicInteger();

    public void increment() {
        messageCount.incrementAndGet();
    }

    @Scheduled(fixedRate = 5000)
    public void logThroughput() {
        int count = messageCount.getAndSet(0);
        if (count > 0) {
            // Counts every processing step, so one order is counted several times
            log.info("Throughput: {} processing steps/second", String.format("%.1f", count / 5.0));
        }
    }
}
