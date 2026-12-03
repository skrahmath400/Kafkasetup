package com.kafkaworking.project.dto;

import java.util.Set;

import com.kafkaworking.project.entity.Permission;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateRoleRequest(
        @NotNull @Pattern(regexp = "[A-Z][A-Z0-9_]{1,29}",
                message = "use 2 to 30 capital letters, digits or _, starting with a letter") String name,
        @Size(max = 200) String description,
        @NotNull Set<@NotNull Permission> permissions) {
}
