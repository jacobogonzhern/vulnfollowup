package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Valoración CVSS Base que envía el cliente (schema AssessmentRequest del contrato).
 * Aquí solo se comprueba que los campos vengan; que sean coherentes entre sí lo decide CvssValidator.
 */
public record AssessmentRequest(
        @NotBlank(message = "La versión CVSS es obligatoria")
        String cvssVersion,

        @NotBlank(message = "El vector CVSS es obligatorio")
        @Size(max = 200, message = "El vector admite como máximo 200 caracteres")
        String vector,

        @NotNull(message = "La puntuación base es obligatoria")
        BigDecimal baseScore,

        @NotNull(message = "La severidad es obligatoria")
        Severity severity) {
}
