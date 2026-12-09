package com.vulnfollowup.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Responsable y fecha objetivo (schema AssignmentRequest del contrato).
 * assigneeId = null quita el responsable. targetDate es opcional.
 */
public record AssignmentRequest(
        Long assigneeId,

        LocalDate targetDate,

        @NotNull(message = "La versión es obligatoria")
        Integer version) {
}
