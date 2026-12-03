package com.kafkaworking.project.security;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.kafkaworking.project.entity.Permission;
import com.kafkaworking.project.entity.Role;
import com.kafkaworking.project.entity.User;
import com.kafkaworking.project.repository.RoleRepository;
import com.kafkaworking.project.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/** The one place that turns a user or a role name into permissions. */
@Component
@RequiredArgsConstructor
public class AccessService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public Set<Permission> ofRole(String roleName) {
        if (Role.ADMIN.equals(roleName)) {
            return EnumSet.allOf(Permission.class);
        }
        Set<Permission> permissions = EnumSet.noneOf(Permission.class);
        if (roleName != null) {
            roleRepository.findById(roleName).ifPresent(role -> permissions.addAll(role.getPermissions()));
        }
        return permissions;
    }

    public Set<Permission> ofUser(Long userId) {
        return ofRole(roleOf(userId));
    }

    public boolean isAdmin(Long userId) {
        return Role.ADMIN.equals(roleOf(userId));
    }

    private String roleOf(Long userId) {
        return userRepository.findById(userId).map(User::getRole).orElse(null);
    }
}
