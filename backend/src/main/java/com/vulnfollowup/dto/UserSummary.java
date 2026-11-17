package com.vulnfollowup.dto;

import com.vulnfollowup.domain.AppUser;

/** Resumen de un usuario (schema UserSummary del contrato). */
public record UserSummary(Long id, String username, String fullName) {

    public static UserSummary from(AppUser user) {
        return user == null ? null : new UserSummary(user.getId(), user.getUsername(), user.getFullName());
    }
}
