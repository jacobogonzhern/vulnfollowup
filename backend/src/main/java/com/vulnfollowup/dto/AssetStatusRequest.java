package com.vulnfollowup.dto;

import com.vulnfollowup.domain.AssetStatus;
import jakarta.validation.constraints.NotNull;

/** Cuerpo del PATCH /api/assets/{id}/status: activar (ACTIVE) o desactivar (INACTIVE). */
public record AssetStatusRequest(
        @NotNull(message = "El estado es obligatorio")
        AssetStatus status) {
}
