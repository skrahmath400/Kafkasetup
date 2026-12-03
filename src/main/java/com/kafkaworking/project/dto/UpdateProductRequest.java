package com.kafkaworking.project.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Stock is not here: it changes only through restock, orders and releases. Empty salePrice ends a sale. */
public record UpdateProductRequest(
        @NotBlank String name,
        String description,
        @NotNull @Positive BigDecimal price,
        @Positive BigDecimal salePrice) {
}
