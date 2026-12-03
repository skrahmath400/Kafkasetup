package com.kafkaworking.project.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.kafkaworking.project.dto.CreateOrderRequest;
import com.kafkaworking.project.dto.OrderResponse;
import com.kafkaworking.project.security.CurrentUser;
import com.kafkaworking.project.security.OrderAccess;
import com.kafkaworking.project.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderAccess orderAccess;

    @PostMapping("/place")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@Valid @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return OrderResponse.from(orderService.placeOrder(CurrentUser.id(jwt), request));
    }

    /** The caller's 50 newest orders. */
    @GetMapping
    public List<OrderResponse> myOrders(@AuthenticationPrincipal Jwt jwt) {
        return orderService.recentOrdersOf(CurrentUser.id(jwt)).stream().map(OrderResponse::from).toList();
    }

    /** Everyone's 50 newest orders. Admin only, see SecurityConfig. */
    @GetMapping("/all")
    public List<OrderResponse> allOrders() {
        return orderService.recentOrders().stream().map(OrderResponse::from).toList();
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(@PathVariable Long orderId, @AuthenticationPrincipal Jwt jwt) {
        return OrderResponse.from(orderAccess.require(orderId, jwt));
    }
}
