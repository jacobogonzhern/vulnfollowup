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
public class ErrorResponse {

    private Instant timestamp;
    private int status;
    private String error;
    private String message;
    private String path;
    private List<ErrorDetail> details;

    public ErrorResponse(Instant timestamp, int status, String error, String message, String path, List<ErrorDetail> details) {
        this.timestamp = timestamp;
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.details = details;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public List<ErrorDetail> getDetails() {
        return details;
    }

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
