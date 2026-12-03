package com.kafkaworking.project.validation;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.CreateOrderRequest;
import com.kafkaworking.project.entity.Product;

/** Early answer for the customer. InventoryService still makes the real, atomic reservation. */
@Component
public class StockValidator implements OrderValidator {

    @Override
    public void validate(CreateOrderRequest request, Product product) {
        if (product.getStockCount() < request.quantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only " + product.getStockCount() + " left in stock");
        }
    }
}
