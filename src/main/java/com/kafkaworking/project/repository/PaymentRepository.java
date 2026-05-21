package com.kafkaworking.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.kafkaworking.project.entity.PaymentTransaction;

public interface PaymentRepository extends JpaRepository<PaymentTransaction, Long> {
    boolean existsByOrderIdAndPaymentStatus(Long orderId, String paymentStatus);
}
