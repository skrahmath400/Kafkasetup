package com.kafkaworking.project.security;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import com.kafkaworking.project.entity.Permission;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/** Stateless login: every request carries a signed token, the server keeps no session. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, AccessService access) throws Exception {
        // CSRF protection is for cookie logins; this API only accepts the Authorization header
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                        // The payment gateway has no login; its signature is checked instead
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/webhook").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/products/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error").permitAll()
                        // Rules name permissions, never roles, so new roles need no code change
                        .requestMatchers("/api/v1/products/**").hasAuthority(Permission.MANAGE_PRODUCTS.name())
                        // Assigning a role needs the list of roles
                        .requestMatchers(HttpMethod.GET, "/api/v1/roles/**")
                        .hasAnyAuthority(Permission.MANAGE_ROLES.name(), Permission.MANAGE_USERS.name())
                        .requestMatchers("/api/v1/roles/**").hasAuthority(Permission.MANAGE_ROLES.name())
                        .requestMatchers("/api/v1/users/**").hasAuthority(Permission.MANAGE_USERS.name())
                        .requestMatchers("/api/v1/orders/all", "/api/v1/payments/all")
                        .hasAuthority(Permission.VIEW_ALL_ORDERS.name())
                        .requestMatchers("/api/v1/kafka/**").hasAuthority(Permission.VIEW_SYSTEM.name())
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(authenticationConverter(access))));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    JwtEncoder jwtEncoder(@Value("${app.security.jwt-secret}") String secret) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key(secret)));
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${app.security.jwt-secret}") String secret) {
        return NimbusJwtDecoder.withSecretKey(key(secret)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    private static SecretKey key(String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    // The token says who is calling; permissions come from the database, so changes work at once
    private static Converter<Jwt, AbstractAuthenticationToken> authenticationConverter(AccessService access) {
        return jwt -> new JwtAuthenticationToken(jwt, access.ofUser(CurrentUser.id(jwt)).stream()
                .map(permission -> new SimpleGrantedAuthority(permission.name()))
                .toList());
    }
}
