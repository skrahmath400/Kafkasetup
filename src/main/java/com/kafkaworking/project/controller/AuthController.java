package com.kafkaworking.project.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.kafkaworking.project.dto.AuthResponse;
import com.kafkaworking.project.dto.LoginRequest;
import com.kafkaworking.project.dto.RegisterRequest;
import com.kafkaworking.project.dto.UserResponse;
import com.kafkaworking.project.entity.Role;
import com.kafkaworking.project.entity.User;
import com.kafkaworking.project.repository.UserRepository;
import com.kafkaworking.project.security.AccessService;
import com.kafkaworking.project.security.CurrentUser;
import com.kafkaworking.project.security.TokenService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AccessService access;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        // BCrypt reads only 72 bytes, and some characters take several
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is too long");
        }
        if (userRepository.findFirstByEmailIgnoreCaseAndPasswordHashIsNotNull(request.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This email is already registered");
        }
        User user = userRepository.save(new User(null, request.username(), request.email(),
                passwordEncoder.encode(request.password()), Role.CUSTOMER));
        return signedIn(user);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        // One message for both cases, so nobody learns which emails exist
        User user = userRepository.findFirstByEmailIgnoreCaseAndPasswordHashIsNotNull(request.email())
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
        return signedIn(user);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userRepository.findById(CurrentUser.id(jwt)).map(this::response)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account no longer exists"));
    }

    private AuthResponse signedIn(User user) {
        return new AuthResponse(tokenService.issue(user), response(user));
    }

    private UserResponse response(User user) {
        return UserResponse.from(user, access.ofRole(user.getRole()));
    }
}
