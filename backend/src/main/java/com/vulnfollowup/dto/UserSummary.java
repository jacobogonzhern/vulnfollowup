package com.vulnfollowup.dto;

import com.vulnfollowup.domain.AppUser;

/** Resumen de un usuario (schema UserSummary del contrato). */
public class UserSummary {

    private Long id;
    private String username;
    private String fullName;

    public UserSummary(Long id, String username, String fullName) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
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

    public static UserSummary from(AppUser user) {
        return user == null ? null : new UserSummary(user.getId(), user.getUsername(), user.getFullName());
    }
}
