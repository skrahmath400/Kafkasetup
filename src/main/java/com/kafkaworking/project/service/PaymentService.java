package com.kafkaworking.project.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import com.kafkaworking.project.dto.OrderEvent;
import com.kafkaworking.project.dto.UserActivity;
import com.kafkaworking.project.entity.PaymentTransaction;
import com.kafkaworking.project.repository.PaymentRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ThroughputMonitor monitor;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.order-notification-topic}")
    private String notificationTopic;

    @Value("${app.kafka.order-paid-topic}")
    private String paidTopic;

    @Value("${app.kafka.order-failed-topic}")
    private String failedTopic;

    @KafkaListener(topics = "${app.kafka.order-placed-topic}", groupId = "payment-group", concurrency = "${app.kafka.consumer-concurrency}")
    @Transactional
    public void processPayment(OrderEvent event) {
        monitor.increment();

        // --- IDEMPOTENCY CHECK ---
        boolean alreadyPaid = paymentRepository.existsByOrderIdAndPaymentStatus(event.getOrderId(), "SUCCESS");
        if (alreadyPaid) {
            System.err.println(
                    "⚠️ [PAYMENT] Duplicate Event Detected! Skipping bank charge for Order " + event.getOrderId());

            // Forward the success event downstream again just in case it got lost
            // previously
            event.setStatus("PAID");
            kafkaTemplate.send(paidTopic, event.getOrderId().toString(), event);
            return;
        }
        // -------------------------

        System.out.println("💳 [PAYMENT] Processing payment for Order: " + event.getOrderId());

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setOrderId(event.getOrderId());
        transaction.setAmount(event.getTotalAmount());
        transaction.setTransactionId(UUID.randomUUID().toString());

        // Mock Third-Party Bank API Call
        boolean isBankSuccess = simulateBankThirdPartyApi(event.getTotalAmount());

        if (!isBankSuccess) {
            System.err.println("❌ [PAYMENT] Bank Declined Transaction for Order: " + event.getOrderId());
            transaction.setPaymentStatus("FAILED");
            paymentRepository.save(transaction);

            event.setStatus("PAYMENT_FAILED");
            kafkaTemplate.send(failedTopic, event.getOrderId().toString(), event);
        } else {
            transaction.setPaymentStatus("SUCCESS");
            paymentRepository.save(transaction);

            event.setStatus("PAID");
            kafkaTemplate.send(paidTopic, event.getOrderId().toString(), event);

            UserActivity activity = new UserActivity(
                    String.valueOf(event.getUserId()),
                    "User" + event.getUserId(),
                    "PAYMENT_SUCCESS",
                    String.valueOf(System.currentTimeMillis()));
            kafkaTemplate.send(notificationTopic, event.getOrderId().toString(), activity);

            System.out.println("✅ [PAYMENT] Payment processed successfully for Order: " + event.getOrderId());
        }
    }

    private boolean simulateBankThirdPartyApi(Double amount) {
        // Realistic Fraud/Limit Rule: Any single transaction over 50,000 gets declined
        // by the bank
        return amount <= 1000000.0;
    }
}
