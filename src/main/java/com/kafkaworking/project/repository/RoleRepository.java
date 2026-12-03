package com.kafkaworking.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kafkaworking.project.entity.Role;

public interface RoleRepository extends JpaRepository<Role, String> {
}
