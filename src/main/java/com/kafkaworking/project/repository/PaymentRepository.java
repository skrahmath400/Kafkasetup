package com.kafkaworking.project.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.kafkaworking.project.entity.PaymentStatus;
import com.kafkaworking.project.entity.PaymentTransaction;

public interface PaymentRepository extends JpaRepository<PaymentTransaction, Long> {

    List<PaymentTransaction> findByOrderId(Long orderId);

    Optional<PaymentTransaction> findByTransactionId(String transactionId);

    List<PaymentTransaction> findByPaymentStatusAndExpiresAtBefore(PaymentStatus status, Instant time);

    /**
     * Changes the status only if it is still {@code from}. When the webhook and the expiry job
     * race each other, exactly one of them gets 1 back.
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update PaymentTransaction p set p.paymentStatus = :to where p.id = :id and p.paymentStatus = :from")
    int changeStatus(@Param("id") Long id, @Param("from") PaymentStatus from, @Param("to") PaymentStatus to);
}
