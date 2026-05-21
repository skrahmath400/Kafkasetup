package com.kafkaworking.project.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import com.kafkaworking.project.dto.OrderEvent;
import com.kafkaworking.project.repository.ProductRepository;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ThroughputMonitor monitor;

    @Autowired
    private KafkaTemplate<String, OrderEvent> kafkaTemplate;

    @Value("${app.kafka.order-completed-topic}")
    private String completedTopic;

    @KafkaListener(topics = "${app.kafka.order-paid-topic}", groupId = "inventory-group", concurrency = "${app.kafka.consumer-concurrency}")
    @Transactional
    public void validateStock(OrderEvent event) {
        monitor.increment();
        System.out.println("📦 [INVENTORY] Checking stock for Product: " + event.getProductId());
        
        productRepository.findById(event.getProductId()).ifPresent(product -> {
            if (product.getStockCount() >= event.getQuantity()) {
                product.setStockCount(product.getStockCount() - event.getQuantity());
                productRepository.save(product);
                
                event.setStatus("COMPLETED");
                kafkaTemplate.send(completedTopic, event.getOrderId().toString(), event);
                System.out.println("✅ [INVENTORY] Stock deducted successfully for Order: " + event.getOrderId());
            } else {
                System.err.println("❌ [INVENTORY] Out of stock for Order: " + event.getOrderId());
            }
        });
    }
}
 