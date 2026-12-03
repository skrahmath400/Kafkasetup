package com.kafkaworking.project.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.kafkaworking.project.entity.PaymentStatus;

public record CheckoutResponse(Long orderId, BigDecimal amount, PaymentStatus status, String gatewayPaymentId,
        String upiLink, Instant expiresAt) {
}
