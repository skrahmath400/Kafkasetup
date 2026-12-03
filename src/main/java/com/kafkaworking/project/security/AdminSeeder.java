package com.kafkaworking.project.security;

import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.kafkaworking.project.entity.Permission;
import com.kafkaworking.project.entity.Role;
import com.kafkaworking.project.entity.User;
import com.kafkaworking.project.repository.RoleRepository;
import com.kafkaworking.project.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Creates the starting roles and the first admin, since registration only creates customers. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.security.admin-email}")
    private String email;

    @Value("${app.security.admin-password}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        // MANAGER is only a starting example, so it is not recreated once someone deletes it
        if (roleRepository.count() == 0) {
            roleRepository.save(new Role("MANAGER", "Looks after the shop", Set.of(Permission.MANAGE_PRODUCTS)));
        }
        seedSystemRole(Role.ADMIN, "Can do everything");
        seedSystemRole(Role.CUSTOMER, "Shops and sees their own orders");

        if (userRepository.findFirstByEmailIgnoreCaseAndPasswordHashIsNotNull(email).isEmpty()) {
            userRepository.save(new User(null, "Admin", email, passwordEncoder.encode(password), Role.ADMIN));
            log.info("Admin account created: {}", email);
        }
    }

    private void seedSystemRole(String name, String description) {
        if (!roleRepository.existsById(name)) {
            roleRepository.save(new Role(name, description, Set.of()));
        }
    }
}
