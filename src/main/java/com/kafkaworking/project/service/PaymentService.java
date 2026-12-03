package com.kafkaworking.project.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.CheckoutResponse;
import com.kafkaworking.project.dto.OrderEvent;
import com.kafkaworking.project.dto.PaymentWebhook;
import com.kafkaworking.project.dto.UserActivity;
import com.kafkaworking.project.entity.OrderStatus;
import com.kafkaworking.project.entity.PaymentStatus;
import com.kafkaworking.project.entity.PaymentTransaction;
import com.kafkaworking.project.entity.ProductOrder;
import com.kafkaworking.project.gateway.PaymentGateway;
import com.kafkaworking.project.outbox.Outbox;
import com.kafkaworking.project.repository.OrderRepository;
import com.kafkaworking.project.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * UPI payment life cycle: CREATED -> SUCCESS, FAILED or EXPIRED. Money that arrives after a
 * request was closed goes to REFUNDED.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PaymentGateway gateway;
    private final Outbox outbox;
    private final TransactionTemplate transactionTemplate;
    private final ThroughputMonitor monitor;

    @Value("${app.kafka.order-awaiting-payment-topic}")
    private String awaitingPaymentTopic;

    @Value("${app.kafka.order-paid-topic}")
    private String paidTopic;

    @Value("${app.kafka.order-failed-topic}")
    private String failedTopic;

    @Value("${app.kafka.order-notification-topic}")
    private String notificationTopic;

    @Value("${app.payment.expiry}")
    private Duration expiry;

    /** Stock is held, so create the UPI request and wait for the customer. */
    @KafkaListener(topics = "${app.kafka.order-reserved-topic}", groupId = "payment-group", concurrency = "${app.kafka.consumer-concurrency}")
    public void requestPayment(OrderEvent event) {
        monitor.increment();

        // Idempotency: one payment request per order. Same key means same partition, so no parallel duplicates.
        if (!paymentRepository.findByOrderId(event.getOrderId()).isEmpty()) {
            return;
        }
        // The gateway is called outside the database transaction, so a slow provider holds no connection
        PaymentTransaction payment = newPayment(event);
        transactionTemplate.executeWithoutResult(tx -> {
            paymentRepository.save(payment);
            event.setStatus(OrderStatus.AWAITING_PAYMENT);
            outbox.add(awaitingPaymentTopic, event.getOrderId(), event);
        });
        log.info("UPI payment requested for order {}", event.getOrderId());
    }

    public CheckoutResponse checkout(Long orderId) {
        PaymentTransaction payment = paymentRepository.findByOrderId(orderId).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No payment request yet for order: " + orderId));
        return new CheckoutResponse(orderId, payment.getAmount(), payment.getPaymentStatus(),
                payment.getTransactionId(), payment.getUpiLink(), payment.getExpiresAt());
    }

    /**
     * Applies the gateway's answer. Gateways repeat callbacks: events are written only by the call
     * that actually changes the status, in the same transaction.
     */
    public void handleWebhook(PaymentWebhook webhook) {
        PaymentStatus result = switch (String.valueOf(webhook.status())) {
            case "SUCCESS" -> PaymentStatus.SUCCESS;
            case "FAILED" -> PaymentStatus.FAILED;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown status");
        };
        PaymentTransaction payment = find(webhook.gatewayPaymentId());
        if (webhook.amount() == null || payment.getAmount().compareTo(webhook.amount()) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount does not match");
        }

        transactionTemplate.executeWithoutResult(tx -> {
            if (paymentRepository.changeStatus(payment.getId(), PaymentStatus.CREATED, result) == 1) {
                if (result == PaymentStatus.SUCCESS) {
                    addSuccessEvents(payment.getOrderId());
                } else {
                    addFailureEvent(payment.getOrderId(), OrderStatus.PAYMENT_FAILED);
                }
            }
        });

        if (result == PaymentStatus.SUCCESS
                && find(webhook.gatewayPaymentId()).getPaymentStatus() == PaymentStatus.EXPIRED) {
            // The customer paid too late and the stock is already released
            gateway.refund(payment.getTransactionId(), payment.getAmount());
            paymentRepository.changeStatus(payment.getId(), PaymentStatus.EXPIRED, PaymentStatus.REFUNDED);
        }
    }

    @Scheduled(fixedDelayString = "${app.payment.expiry-check-ms}")
    public void expireUnpaid() {
        for (PaymentTransaction payment : paymentRepository
                .findByPaymentStatusAndExpiresAtBefore(PaymentStatus.CREATED, Instant.now())) {
            transactionTemplate.executeWithoutResult(tx -> {
                if (paymentRepository.changeStatus(payment.getId(), PaymentStatus.CREATED,
                        PaymentStatus.EXPIRED) == 1) {
                    log.info("Payment for order {} expired", payment.getOrderId());
                    addFailureEvent(payment.getOrderId(), OrderStatus.PAYMENT_EXPIRED);
                }
            });
        }
    }

    private PaymentTransaction newPayment(OrderEvent event) {
        PaymentGateway.UpiPaymentRequest request = gateway.createUpiPayment(event.getOrderId(),
                event.getTotalAmount());

        PaymentTransaction payment = new PaymentTransaction();
        payment.setOrderId(event.getOrderId());
        payment.setUserId(event.getUserId());
        payment.setAmount(event.getTotalAmount());
        payment.setPaymentStatus(PaymentStatus.CREATED);
        payment.setTransactionId(request.gatewayPaymentId());
        payment.setUpiLink(request.upiLink());
        payment.setExpiresAt(Instant.now().plus(expiry));
        return payment;
    }

    private PaymentTransaction find(String gatewayPaymentId) {
        return paymentRepository.findByTransactionId(gatewayPaymentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown payment"));
    }

    private void addSuccessEvents(Long orderId) {
        OrderEvent event = eventFor(orderId, OrderStatus.PAID);
        outbox.add(paidTopic, orderId, event);
        outbox.add(notificationTopic, orderId, new UserActivity(String.valueOf(event.getUserId()),
                "User" + event.getUserId(), "PAYMENT_SUCCESS", String.valueOf(System.currentTimeMillis())));
    }

    private void addFailureEvent(Long orderId, OrderStatus reason) {
        outbox.add(failedTopic, orderId, eventFor(orderId, reason));
    }

    // The callback and the expiry job have no incoming event, so rebuild it from the order
    private OrderEvent eventFor(Long orderId, OrderStatus status) {
        ProductOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Missing order " + orderId));
        return new OrderEvent(orderId, order.getUserId(), order.getProductId(), order.getQuantity(),
                order.getTotalPrice(), status, order.getOrderName());
    }
}
