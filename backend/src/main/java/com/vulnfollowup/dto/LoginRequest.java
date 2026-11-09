package com.vulnfollowup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/auth/login. */
public record LoginRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Size(max = 50, message = "El usuario no puede tener más de 50 caracteres")
        String username,

        @NotBlank(message = "La contraseña es obligatoria")
        String password) {

    // Por defecto un record imprimiría la contraseña si alguien lo escribe en un log.
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + ", password=***]";
    }
}
