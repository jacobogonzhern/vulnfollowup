package com.vulnfollowup.dto;

import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.RoleName;

/**
 * Datos de un usuario que se envían al cliente (schema User del contrato).
 * No incluye el hash de la contraseña: nunca debe salir del servidor.
 */
public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        RoleName role,
        boolean active) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().getName(),
                user.isActive());
    }
}
