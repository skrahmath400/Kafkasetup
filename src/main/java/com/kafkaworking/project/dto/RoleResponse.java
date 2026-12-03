package com.kafkaworking.project.dto;

import java.util.Set;

import com.kafkaworking.project.entity.Permission;
import com.kafkaworking.project.entity.Role;

public record RoleResponse(String name, String description, boolean system, Set<Permission> permissions, long users) {

    public static RoleResponse from(Role role, Set<Permission> permissions, long users) {
        return new RoleResponse(role.getName(), role.getDescription(), role.isSystem(), permissions, users);
    }
}
