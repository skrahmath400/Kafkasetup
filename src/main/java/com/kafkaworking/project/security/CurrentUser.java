package com.kafkaworking.project.security;

import org.springframework.security.oauth2.jwt.Jwt;

/** Reads who is calling from the verified token, never from the request body. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static Long id(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
