package com.kafkaworking.project.dto;

import java.math.BigDecimal;

import com.kafkaworking.project.entity.OrderStatus;
import com.kafkaworking.project.entity.ProductOrder;

public record OrderResponse(Long orderId, Long userId, Long productId, Integer quantity,
        BigDecimal totalPrice, OrderStatus status, String orderName) {

    public static OrderResponse from(ProductOrder order) {
        return new OrderResponse(order.getId(), order.getUserId(), order.getProductId(), order.getQuantity(),
                order.getTotalPrice(), order.getStatus(), order.getOrderName());
    }
}
