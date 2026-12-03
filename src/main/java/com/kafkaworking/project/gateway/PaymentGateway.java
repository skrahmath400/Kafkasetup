package com.kafkaworking.project.gateway;

import java.math.BigDecimal;

/** What the application needs from a payment provider. A real provider is another implementation of this. */
public interface PaymentGateway {

    UpiPaymentRequest createUpiPayment(Long orderId, BigDecimal amount);

    void refund(String gatewayPaymentId, BigDecimal amount);

    record UpiPaymentRequest(String gatewayPaymentId, String upiLink) {
    }
}
