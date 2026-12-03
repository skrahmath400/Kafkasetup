package com.kafkaworking.project.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.CreateOrderRequest;
import com.kafkaworking.project.dto.OrderEvent;
import com.kafkaworking.project.entity.OrderStatus;
import com.kafkaworking.project.entity.Product;
import com.kafkaworking.project.entity.ProductOrder;
import com.kafkaworking.project.repository.OrderRepository;
import com.kafkaworking.project.repository.ProductRepository;
import com.kafkaworking.project.repository.UserRepository;
import com.kafkaworking.project.outbox.Outbox;
import com.kafkaworking.project.validation.OrderValidator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final Outbox outbox;
    private final List<OrderValidator> validators;
    private final ThroughputMonitor monitor;

    @Value("${app.kafka.order-placed-topic}")
    private String placedTopic;

    // The order and its event are saved together; OutboxRelay sends the event afterwards
    @Transactional
    public ProductOrder placeOrder(Long userId, CreateOrderRequest request) {
        if (!userRepository.existsById(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId);
        }
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Product not found: " + request.productId()));

        validators.forEach(validator -> validator.validate(request, product));

        ProductOrder order = new ProductOrder();
        order.setUserId(userId);
        order.setProductId(request.productId());
        order.setQuantity(request.quantity());
        order.setTotalPrice(product.getSellingPrice().multiply(BigDecimal.valueOf(request.quantity())));
        order.setOrderName(request.orderName());
        order.setStatus(OrderStatus.PENDING);

        ProductOrder saved = orderRepository.save(order);

        outbox.add(placedTopic, saved.getId(), new OrderEvent(saved.getId(), saved.getUserId(),
                saved.getProductId(), saved.getQuantity(), saved.getTotalPrice(), saved.getStatus(),
                saved.getOrderName()));
        monitor.increment();
        return saved;
    }

    public List<ProductOrder> recentOrders() {
        return orderRepository.findTop50ByOrderByIdDesc();
    }

    public List<ProductOrder> recentOrdersOf(Long userId) {
        return orderRepository.findTop50ByUserIdOrderByIdDesc(userId);
    }

    public ProductOrder getOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));
    }

    @KafkaListener(topics = "${app.kafka.order-awaiting-payment-topic}", groupId = "order-finalizer-group")
    @Transactional
    public void markAwaitingPayment(OrderEvent event) {
        updateStatus(event.getOrderId(), OrderStatus.AWAITING_PAYMENT);
    }

    @KafkaListener(topics = "${app.kafka.order-paid-topic}", groupId = "order-finalizer-group")
    @Transactional
    public void finalizeOrder(OrderEvent event) {
        monitor.increment();
        updateStatus(event.getOrderId(), OrderStatus.COMPLETED);
    }

    @KafkaListener(topics = "${app.kafka.order-failed-topic}", groupId = "order-finalizer-group")
    @Transactional
    public void markOrderAsFailed(OrderEvent event) {
        // Keep the reason (OUT_OF_STOCK, PAYMENT_FAILED, PAYMENT_EXPIRED) when the event carries one
        updateStatus(event.getOrderId(), event.getStatus() != null ? event.getStatus() : OrderStatus.FAILED);
    }

    // Events can arrive late or twice; the state machine in OrderStatus decides what is allowed
    private void updateStatus(Long orderId, OrderStatus status) {
        if (orderRepository.changeStatus(orderId, status, OrderStatus.allowedBefore(status)) == 1) {
            log.info("Order {} is now {}", orderId, status);
        } else {
            log.debug("Order {} cannot move to {}, event ignored", orderId, status);
        }
    }
}
