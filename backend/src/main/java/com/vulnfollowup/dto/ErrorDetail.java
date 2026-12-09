package com.vulnfollowup.dto;

/** Un error de validación de un campo concreto (por ejemplo: username, "El usuario es obligatorio"). */
public class ErrorDetail {

    private String field;
    private String message;

    public ErrorDetail(String field, String message) {
        this.field = field;
        this.message = message;
    }

    public String getField() {
        return field;
    }

    public String getMessage() {
        return message;
    }
}
