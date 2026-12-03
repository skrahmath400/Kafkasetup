package com.kafkaworking.project.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import com.kafkaworking.project.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    /** The account that can log in with this email. */
    Optional<User> findFirstByEmailIgnoreCaseAndPasswordHashIsNotNull(String email);

    long countByRole(String role);
}
