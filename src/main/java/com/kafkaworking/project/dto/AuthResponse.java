package com.kafkaworking.project.dto;

public record AuthResponse(String token, UserResponse user) {
}
