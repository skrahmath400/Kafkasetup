package com.kafkaworking.project.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.CheckoutResponse;
import com.kafkaworking.project.dto.PaymentWebhook;
import com.kafkaworking.project.entity.PaymentTransaction;
import com.kafkaworking.project.gateway.WebhookSignature;
import com.kafkaworking.project.repository.PaymentRepository;
import com.kafkaworking.project.security.OrderAccess;
import com.kafkaworking.project.service.PaymentService;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;
    private final OrderAccess orderAccess;
    private final WebhookSignature signature;
    private final ObjectMapper objectMapper;

    @GetMapping("/all")
    public List<PaymentTransaction> getAllPayments() {
        return paymentRepository.findAll();
    }

    @GetMapping("/order/{orderId}")
    public List<PaymentTransaction> getPaymentsByOrder(@PathVariable Long orderId,
            @AuthenticationPrincipal Jwt jwt) {
        orderAccess.require(orderId, jwt);
        return paymentRepository.findByOrderId(orderId);
    }

    /** What the customer needs to pay: the UPI link (shown as a button or QR code). */
    @GetMapping("/order/{orderId}/checkout")
    public CheckoutResponse checkout(@PathVariable Long orderId, @AuthenticationPrincipal Jwt jwt) {
        orderAccess.require(orderId, jwt);
        return paymentService.checkout(orderId);
    }

    // The body is read as raw text because the signature covers the exact bytes sent
    @PostMapping("/webhook")
    public void webhook(@RequestBody String body,
            @RequestHeader(name = "X-Signature", required = false) String received) {
        if (!signature.matches(body, received)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid signature");
        }
        try {
            paymentService.handleWebhook(objectMapper.readValue(body, PaymentWebhook.class));
        } catch (JacksonException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid body");
        }
    }
}
