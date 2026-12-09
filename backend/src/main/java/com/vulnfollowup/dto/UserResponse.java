package com.vulnfollowup.dto;

import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.RoleName;

/**
 * Datos de un usuario que se envían al cliente (schema User del contrato).
 * No incluye el hash de la contraseña: nunca debe salir del servidor.
 */
public class UserResponse {

    private Long id;
    private String username;
    private String fullName;
    private String email;
    private RoleName role;
    private boolean active;

    public UserResponse(Long id, String username, String fullName, String email, RoleName role, boolean active) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public RoleName getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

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
