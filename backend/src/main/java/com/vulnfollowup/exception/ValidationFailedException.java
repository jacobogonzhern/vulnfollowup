package com.vulnfollowup.exception;

import com.vulnfollowup.dto.ErrorDetail;

import java.util.List;

/** Datos que no pasan las reglas de negocio (CVSS incoherente, activo inactivo...). Es un 400 con details. */
public class ValidationFailedException extends RuntimeException {

    private final List<ErrorDetail> details;

    public ValidationFailedException(String message, List<ErrorDetail> details) {
        super(message);
        this.details = details;
    }

    public ValidationFailedException(String field, String message) {
        this("Datos no válidos", List.of(new ErrorDetail(field, message)));
    }

    public List<ErrorDetail> getDetails() {
        return details;
    }
}
