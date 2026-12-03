package com.kafkaworking.project.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One row per order the inventory step has handled, so a redelivered event never deducts stock twice. */
@Entity
@Table(schema = "testing", name = "test_stock_reservation")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockReservation {
    @Id
    private Long orderId;
    private boolean reserved;
}
