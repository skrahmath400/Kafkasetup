package com.kafkaworking.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.kafkaworking.project.entity.ProdutOrder;

public interface OrderRepository extends JpaRepository<ProdutOrder, Long> {
}
