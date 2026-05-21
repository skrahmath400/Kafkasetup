package com.kafkaworking.project.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ThroughputMonitor {
    
    private final AtomicInteger messageCount = new AtomicInteger(0);

    public void increment() {
        messageCount.incrementAndGet();
    }

    @Scheduled(fixedRate = 5000) // Every 5 seconds
    public void logThroughput() {
        int count = messageCount.getAndSet(0);
        // Each of the 3 services increments this, so we divide by 3 to get unique order throughput
        System.out.println("--------------------------------------");
        System.out.println("🚀 [MONITOR] REAL-TIME LOAD: " + (count / 5) + " messages/second processed across all services");
        System.out.println("--------------------------------------");
    }
}
