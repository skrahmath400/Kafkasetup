package com.kafkaworking.project.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.kafkaworking.project.dto.OrderEvent;
import com.kafkaworking.project.entity.OrderStatus;
import com.kafkaworking.project.entity.StockReservation;
import com.kafkaworking.project.outbox.Outbox;
import com.kafkaworking.project.repository.ProductRepository;
import com.kafkaworking.project.repository.StockReservationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductRepository productRepository;
    private final StockReservationRepository reservationRepository;
    private final TransactionTemplate transactionTemplate;
    private final Outbox outbox;
    private final ThroughputMonitor monitor;

    @Value("${app.kafka.order-reserved-topic}")
    private String reservedTopic;

    @Value("${app.kafka.order-failed-topic}")
    private String failedTopic;

    /** Step 1 of the saga: hold the stock before asking the customer to pay. */
    @KafkaListener(topics = "${app.kafka.order-placed-topic}", groupId = "inventory-group", concurrency = "${app.kafka.consumer-concurrency}")
    public void reserveStock(OrderEvent event) {
        monitor.increment();

        // The stock change and the outcome event commit together
        transactionTemplate.executeWithoutResult(tx -> {
            // Already handled: its event was saved in the same transaction
            if (reservationRepository.existsById(event.getOrderId())) {
                return;
            }
            if (reserve(event).isReserved()) {
                outbox.add(reservedTopic, event.getOrderId(), event);
            } else {
                event.setStatus(OrderStatus.OUT_OF_STOCK);
                outbox.add(failedTopic, event.getOrderId(), event);
            }
        });
    }

    /** Compensation: give the stock back when the order fails. */
    @KafkaListener(topics = "${app.kafka.order-failed-topic}", groupId = "inventory-release-group")
    public void releaseStock(OrderEvent event) {
        transactionTemplate.executeWithoutResult(tx -> {
            if (reservationRepository.release(event.getOrderId()) == 1) {
                productRepository.restoreStock(event.getProductId(), event.getQuantity());
                log.info("Released stock for order {}", event.getOrderId());
            }
        });
    }

    private StockReservation reserve(OrderEvent event) {
        boolean reserved = productRepository.deductStock(event.getProductId(), event.getQuantity()) == 1;
        log.info("Stock for order {}, product {}: {}", event.getOrderId(), event.getProductId(),
                reserved ? "reserved" : "not available");
        return reservationRepository.save(new StockReservation(event.getOrderId(), reserved));
    }
}
