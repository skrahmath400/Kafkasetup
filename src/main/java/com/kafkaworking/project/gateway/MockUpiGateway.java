package com.kafkaworking.project.gateway;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/** Stands in for a real provider. No money moves. */
@Slf4j
@Component
public class MockUpiGateway implements PaymentGateway {

    @Override
    public UpiPaymentRequest createUpiPayment(Long orderId, BigDecimal amount) {
        String paymentId = "mock_" + UUID.randomUUID();
        // UPI deep link: pa = payee address, pn = payee name, am = amount, cu = currency, tr = reference
        String link = "upi://pay?pa=demo@invalid&pn=Kafkworking&am=" + amount.toPlainString()
                + "&cu=INR&tr=" + paymentId;
        return new UpiPaymentRequest(paymentId, link);
    }

    @Override
    public void refund(String gatewayPaymentId, BigDecimal amount) {
        log.info("Mock refund of {} for payment {}", amount, gatewayPaymentId);
    }
}
