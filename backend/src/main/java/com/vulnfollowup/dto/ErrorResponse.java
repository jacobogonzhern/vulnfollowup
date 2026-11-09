package com.vulnfollowup.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Formato único de todos los errores de la API (schema ErrorResponse del contrato A06).
 * "details" solo aparece cuando hay errores de validación por campo.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<ErrorDetail> details) {

    /** Error sin detalles por campo. */
    public static ErrorResponse of(HttpStatus status, String message, String path) {
        return new ErrorResponse(now(), status.value(), status.getReasonPhrase(), message, path, null);
    }

    /** Error de validación con el detalle de cada campo incorrecto. */
    public static ErrorResponse of(HttpStatus status, String message, String path, List<ErrorDetail> details) {
        return new ErrorResponse(now(), status.value(), status.getReasonPhrase(), message, path, details);
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
