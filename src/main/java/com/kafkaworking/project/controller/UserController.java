package com.kafkaworking.project.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.RoleRequest;
import com.kafkaworking.project.dto.UserResponse;
import com.kafkaworking.project.entity.Role;
import com.kafkaworking.project.entity.User;
import com.kafkaworking.project.repository.RoleRepository;
import com.kafkaworking.project.repository.UserRepository;
import com.kafkaworking.project.security.AccessService;
import com.kafkaworking.project.security.CurrentUser;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Needs MANAGE_USERS, see SecurityConfig. Accounts are created through /api/v1/auth/register. */
@Slf4j
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AccessService access;

    @GetMapping("/all")
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(this::response).toList();
    }

    @PutMapping("/{userId}/role")
    public UserResponse changeRole(@PathVariable Long userId, @Valid @RequestBody RoleRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        // Also guarantees there is always at least one admin left
        if (userId.equals(CurrentUser.id(jwt))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot change your own role");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
        if (user.getPasswordHash() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This user has no login");
        }
        if (!roleRepository.existsById(request.role())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found: " + request.role());
        }
        requireMayChange(CurrentUser.id(jwt), user.getRole(), request.role());
        user.setRole(request.role());
        userRepository.save(user);
        log.info("User {} gave user {} the role {}", jwt.getSubject(), userId, request.role());
        return response(user);
    }

    // Nobody can hand out, or take away, more than they have; ADMIN is for admins only
    private void requireMayChange(Long callerId, String from, String to) {
        boolean touchesAdmin = Role.ADMIN.equals(from) || Role.ADMIN.equals(to);
        var held = access.ofUser(callerId);
        if ((touchesAdmin && !access.isAdmin(callerId))
                || !held.containsAll(access.ofRole(from)) || !held.containsAll(access.ofRole(to))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "That role is above your own permissions");
        }
    }

    private UserResponse response(User user) {
        return UserResponse.from(user, access.ofRole(user.getRole()));
    }
}
