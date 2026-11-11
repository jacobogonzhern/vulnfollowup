package com.vulnfollowup.dto;

/** Respuesta de POST /api/auth/login (schema LoginResponse del contrato). */
public record LoginResponse(
        String token,
        String tokenType,
        long expiresIn,
        UserResponse user) {
}
