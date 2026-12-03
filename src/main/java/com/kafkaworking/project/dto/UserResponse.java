package com.kafkaworking.project.dto;

import java.util.Set;

import com.kafkaworking.project.entity.Permission;
import com.kafkaworking.project.entity.User;

public record UserResponse(Long id, String username, String email, String role, Set<Permission> permissions) {

    public static UserResponse from(User user, Set<Permission> permissions) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole(), permissions);
    }
}
