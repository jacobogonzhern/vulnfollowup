package com.vulnfollowup.dto;

/** Un error de validación de un campo concreto (por ejemplo: username, "El usuario es obligatorio"). */
public record ErrorDetail(String field, String message) {
}
