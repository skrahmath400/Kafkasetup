package com.kafkaworking.project.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** No user id or total: the user comes from the login token and the server calculates the price. */
public record CreateOrderRequest(
        @NotNull Long productId,
        @NotNull @Positive Integer quantity,
        String orderName) {
}
