package com.kafkaworking.project.controller;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.CreateRoleRequest;
import com.kafkaworking.project.dto.PermissionResponse;
import com.kafkaworking.project.dto.RoleResponse;
import com.kafkaworking.project.dto.UpdateRoleRequest;
import com.kafkaworking.project.entity.Permission;
import com.kafkaworking.project.entity.Role;
import com.kafkaworking.project.repository.RoleRepository;
import com.kafkaworking.project.repository.UserRepository;
import com.kafkaworking.project.security.AccessService;
import com.kafkaworking.project.security.CurrentUser;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** The role master. Who may call it is set in SecurityConfig. */
@Slf4j
@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final AccessService access;

    @GetMapping
    public List<RoleResponse> roles() {
        return roleRepository.findAll().stream()
                .sorted(Comparator.comparing(Role::getName))
                .map(this::response)
                .toList();
    }

    @GetMapping("/permissions")
    public List<PermissionResponse> permissions() {
        return Arrays.stream(Permission.values()).map(p -> new PermissionResponse(p, p.description())).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoleResponse create(@Valid @RequestBody CreateRoleRequest request, @AuthenticationPrincipal Jwt jwt) {
        // save() would silently overwrite a role with the same name
        if (roleRepository.existsById(request.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This role already exists");
        }
        requireHeld(request.permissions(), jwt);
        Role role = roleRepository.save(
                new Role(request.name(), request.description(), new HashSet<>(request.permissions())));
        log.info("User {} created role {} with {}", jwt.getSubject(), role.getName(), role.getPermissions());
        return response(role);
    }

    @PutMapping("/{name}")
    public RoleResponse update(@PathVariable String name, @Valid @RequestBody UpdateRoleRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        Role role = editable(name, jwt);
        requireHeld(request.permissions(), jwt);
        role.setDescription(request.description());
        role.setPermissions(new HashSet<>(request.permissions()));
        roleRepository.save(role);
        log.info("User {} changed role {} to {}", jwt.getSubject(), name, request.permissions());
        return response(role);
    }

    @DeleteMapping("/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String name, @AuthenticationPrincipal Jwt jwt) {
        Role role = editable(name, jwt);
        if (userRepository.countByRole(name) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Give its users another role first");
        }
        roleRepository.delete(role);
        log.info("User {} deleted role {}", jwt.getSubject(), name);
    }

    private Role editable(String name, Jwt jwt) {
        Role role = roleRepository.findById(name)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found: " + name));
        if (role.isSystem()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, name + " is a system role and cannot be changed");
        }
        requireHeld(role.getPermissions(), jwt);
        return role;
    }

    // Otherwise someone who manages roles could give themselves any permission
    private void requireHeld(Set<Permission> permissions, Jwt jwt) {
        if (!access.ofUser(CurrentUser.id(jwt)).containsAll(permissions)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can only manage permissions that you have yourself");
        }
    }

    private RoleResponse response(Role role) {
        return RoleResponse.from(role, access.ofRole(role.getName()), userRepository.countByRole(role.getName()));
    }
}
