package com.kafkaworking.project.validation;

import com.kafkaworking.project.dto.CreateOrderRequest;
import com.kafkaworking.project.entity.Product;

/** A rule checked before an order is created. Every bean of this type is applied. */
public interface OrderValidator {

    void validate(CreateOrderRequest request, Product product);
}
