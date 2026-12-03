package com.kafkaworking.project.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kafkaworking.project.dto.CheckoutResponse;
import com.kafkaworking.project.dto.PaymentWebhook;
import com.kafkaworking.project.security.OrderAccess;
import com.kafkaworking.project.service.PaymentService;

import lombok.RequiredArgsConstructor;

/** Local testing only: imitates the customer approving or rejecting in their UPI app. */
@RestController
@RequestMapping("/api/v1/mock-upi")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.payment.mock-enabled", havingValue = "true")
public class MockUpiController {

    private final PaymentService paymentService;
    private final OrderAccess orderAccess;

    @PostMapping("/{orderId}")
    public CheckoutResponse pay(@PathVariable Long orderId, @RequestParam(defaultValue = "SUCCESS") String result,
            @AuthenticationPrincipal Jwt jwt) {
        orderAccess.requireToPay(orderId, jwt);
        CheckoutResponse checkout = paymentService.checkout(orderId);
        paymentService.handleWebhook(new PaymentWebhook(checkout.gatewayPaymentId(), result, checkout.amount()));
        return paymentService.checkout(orderId);
    }
}
