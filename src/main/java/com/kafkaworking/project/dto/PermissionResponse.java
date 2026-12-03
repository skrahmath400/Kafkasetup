package com.kafkaworking.project.dto;

import com.kafkaworking.project.entity.Permission;

public record PermissionResponse(Permission name, String description) {
}
