package com.kafkaworking.project.dto;

import java.util.Set;

import com.kafkaworking.project.entity.Permission;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateRoleRequest(@Size(max = 200) String description, @NotNull Set<@NotNull Permission> permissions) {
}
