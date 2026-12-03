package com.kafkaworking.project;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.controller.RoleController;
import com.kafkaworking.project.dto.CreateRoleRequest;
import com.kafkaworking.project.dto.UpdateRoleRequest;
import com.kafkaworking.project.entity.Permission;
import com.kafkaworking.project.entity.Role;
import com.kafkaworking.project.repository.RoleRepository;
import com.kafkaworking.project.repository.UserRepository;
import com.kafkaworking.project.security.AccessService;

class RoleRulesTests {

    private final RoleRepository roles = mock(RoleRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final AccessService access = mock(AccessService.class);
    private final RoleController controller = new RoleController(roles, users, access);
    private final Jwt caller = Jwt.withTokenValue("t").header("alg", "HS256").subject("5").build();

    @Test
    void cannotCreateARoleWithMorePermissionsThanYourOwn() {
        when(access.ofUser(5L)).thenReturn(Set.of(Permission.MANAGE_ROLES));

        var request = new CreateRoleRequest("BOSS", null, Set.of(Permission.MANAGE_USERS));
        assertStatus(403, () -> controller.create(request, caller));
        verify(roles, never()).save(any());
    }

    @Test
    void systemRolesAndRolesInUseAreProtected() {
        when(roles.findById(Role.CUSTOMER)).thenReturn(Optional.of(new Role(Role.CUSTOMER, null, Set.of())));
        when(roles.findById("SELLER")).thenReturn(Optional.of(new Role("SELLER", null, Set.of())));
        when(users.countByRole("SELLER")).thenReturn(2L);
        when(access.ofUser(5L)).thenReturn(Set.of(Permission.values()));

        var change = new UpdateRoleRequest(null, Set.of(Permission.MANAGE_USERS));
        assertStatus(409, () -> controller.update(Role.CUSTOMER, change, caller));
        assertStatus(409, () -> controller.delete("SELLER", caller));
        verify(roles, never()).delete(any());
    }

    private static void assertStatus(int status, Runnable call) {
        var error = assertThrows(ResponseStatusException.class, call::run);
        assertEquals(status, error.getStatusCode().value());
    }
}
