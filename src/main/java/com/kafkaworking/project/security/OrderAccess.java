package com.kafkaworking.project.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.entity.Permission;
import com.kafkaworking.project.entity.ProductOrder;
import com.kafkaworking.project.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

/** An order is visible to its owner and to roles that may see all orders. */
@Component
@RequiredArgsConstructor
public class OrderAccess {

    private final OrderRepository orderRepository;
    private final AccessService access;

    public ProductOrder require(Long orderId, Jwt jwt) {
        return find(orderId, jwt, access.ofUser(CurrentUser.id(jwt)).contains(Permission.VIEW_ALL_ORDERS));
    }

    /** Paying is more than looking: only the owner or an admin. */
    public ProductOrder requireToPay(Long orderId, Jwt jwt) {
        return find(orderId, jwt, access.isAdmin(CurrentUser.id(jwt)));
    }

    private ProductOrder find(Long orderId, Jwt jwt, boolean anyOrder) {
        // Someone else's order is "not found", so ids cannot be probed
        return orderRepository.findById(orderId)
                .filter(order -> anyOrder || CurrentUser.id(jwt).equals(order.getUserId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));
    }
}
