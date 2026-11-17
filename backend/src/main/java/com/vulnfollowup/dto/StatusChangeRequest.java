package com.vulnfollowup.dto;

import com.vulnfollowup.domain.VulnerabilityStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cambio de estado de una vulnerabilidad (schema StatusChangeRequest del contrato). */
public record StatusChangeRequest(
        @NotNull(message = "El nuevo estado es obligatorio")
        VulnerabilityStatus status,

        @NotBlank(message = "El comentario es obligatorio")
        String comment,

        @Size(max = 500, message = "La evidencia admite como máximo 500 caracteres")
        String evidence,

        @NotNull(message = "La versión es obligatoria")
        Integer version) {
}
