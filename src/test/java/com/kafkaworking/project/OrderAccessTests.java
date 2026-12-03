package com.kafkaworking.project;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.entity.Permission;
import com.kafkaworking.project.entity.ProductOrder;
import com.kafkaworking.project.repository.OrderRepository;
import com.kafkaworking.project.security.AccessService;
import com.kafkaworking.project.security.OrderAccess;

class OrderAccessTests {

    @Test
    void ownersSeeAndPayOthersNeedPermissionAndOnlyAdminsPayForThem() {
        ProductOrder order = new ProductOrder();
        order.setUserId(7L);
        OrderRepository repository = mock(OrderRepository.class);
        when(repository.findById(1L)).thenReturn(Optional.of(order));
        AccessService roles = mock(AccessService.class);
        when(roles.ofUser(8L)).thenReturn(Set.of(Permission.VIEW_ALL_ORDERS));
        when(roles.ofUser(9L)).thenReturn(Set.of(Permission.MANAGE_PRODUCTS));
        when(roles.isAdmin(99L)).thenReturn(true);
        OrderAccess access = new OrderAccess(repository, roles);

        assertDoesNotThrow(() -> access.require(1L, token("7")));
        assertDoesNotThrow(() -> access.require(1L, token("8")));
        assertThrows(ResponseStatusException.class, () -> access.require(1L, token("9")));
        assertDoesNotThrow(() -> access.requireToPay(1L, token("7")));
        assertDoesNotThrow(() -> access.requireToPay(1L, token("99")));
        assertThrows(ResponseStatusException.class, () -> access.requireToPay(1L, token("8")));
    }

    private static Jwt token(String userId) {
        return Jwt.withTokenValue("t").header("alg", "HS256").subject(userId).build();
    }
}
