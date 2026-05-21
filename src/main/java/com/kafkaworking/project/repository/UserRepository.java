package com.kafkaworking.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.kafkaworking.project.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {}
