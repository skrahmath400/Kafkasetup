package com.kafkaworking.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kafkaworking.project.entity.StockReservation;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {

    /** Returns 1 only the first time, so stock is never given back twice. */
    @Modifying
    @Query("update StockReservation r set r.reserved = false where r.orderId = :orderId and r.reserved = true")
    int release(@Param("orderId") Long orderId);
}
