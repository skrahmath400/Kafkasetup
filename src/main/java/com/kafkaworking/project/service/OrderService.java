package com.kafkaworking.project.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import com.kafkaworking.project.dto.OrderEvent;
import com.kafkaworking.project.entity.ProdutOrder;
import com.kafkaworking.project.repository.OrderRepository;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private KafkaTemplate<String, OrderEvent> kafkaTemplate;

    @Value("${app.kafka.order-placed-topic}")
    private String placedTopic;

    @Autowired
    private ThroughputMonitor monitor;

    @Transactional
    public ProdutOrder placeOrder(OrderEvent orderRequest) {
        ProdutOrder order = new ProdutOrder();
        order.setUserId(orderRequest.getUserId());
        order.setProductId(orderRequest.getProductId());
        order.setQuantity(orderRequest.getQuantity());
        order.setTotalPrice(orderRequest.getTotalAmount());
        order.setOrderName(orderRequest.getOrderName());
        order.setStatus("PENDING");

        ProdutOrder savedOrder = orderRepository.save(order);

        orderRequest.setOrderId(savedOrder.getId());
        orderRequest.setStatus("PENDING");

        kafkaTemplate.send(placedTopic, savedOrder.getId().toString(), orderRequest);
        monitor.increment(); // Record the new order
        return savedOrder;
    }

    @KafkaListener(topics = "${app.kafka.order-completed-topic}", groupId = "order-finalizer-group")
    @Transactional
    public void finalizeOrder(OrderEvent event) {
        monitor.increment(); // Record completion
        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            order.setStatus("COMPLETED");
            orderRepository.save(order);
            System.out.println("✅ [ORDER SERVICE] Order #" + order.getId() + " is now COMPLETED!");
        });
    }

    @KafkaListener(topics = "${app.kafka.order-failed-topic}", groupId = "order-finalizer-group")
    @Transactional
    public void markOrderAsFailed(OrderEvent event) {
        orderRepository.findById(event.getOrderId()).ifPresent(order -> {
            order.setStatus("FAILED");
            orderRepository.save(order);
            System.err.println("🚨 [ORDER SERVICE] Order #" + order.getId() + " is marked as FAILED!");
        });
    }
}
