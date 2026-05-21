package com.kafkaworking.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.kafkaworking.project.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {}
