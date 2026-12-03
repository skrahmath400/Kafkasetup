package com.kafkaworking.project;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.EnumSet;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.CreateOrderRequest;
import com.kafkaworking.project.entity.OrderStatus;
import com.kafkaworking.project.entity.Product;
import com.kafkaworking.project.validation.StockValidator;

class OrderRulesTests {

    @Test
    void finishedOrdersCannotChange() {
        assertTrue(OrderStatus.COMPLETED.next().isEmpty());
        assertTrue(OrderStatus.OUT_OF_STOCK.next().isEmpty());
        assertEquals(EnumSet.of(OrderStatus.PENDING), OrderStatus.allowedBefore(OrderStatus.AWAITING_PAYMENT));
    }

    @Test
    void stockValidatorRefusesOnlyMoreThanAvailable() {
        Product product = new Product(1L, "pen", null, BigDecimal.TEN, 1, null);
        StockValidator validator = new StockValidator();

        assertDoesNotThrow(() -> validator.validate(new CreateOrderRequest(1L, 1, null), product));
        assertThrows(ResponseStatusException.class,
                () -> validator.validate(new CreateOrderRequest(1L, 2, null), product));
    }
}
