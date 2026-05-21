package com.kafkaworking.project.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.kafkaworking.project.dto.OrderEvent;
import com.kafkaworking.project.entity.ProdutOrder;
import com.kafkaworking.project.service.OrderService;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @PostMapping("/place")
    public String placeOrder(@RequestBody OrderEvent orderRequest) {
        ProdutOrder order = orderService.placeOrder(orderRequest);
        return "Order Placed Successfully! Order ID: " + order.getId() + ". Status: " + order.getStatus();
    }
}
