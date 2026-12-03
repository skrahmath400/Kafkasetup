package com.kafkaworking.project.dto;

import java.math.BigDecimal;

/** Body of the gateway callback. status is SUCCESS or FAILED. */
public record PaymentWebhook(String gatewayPaymentId, String status, BigDecimal amount) {
}
