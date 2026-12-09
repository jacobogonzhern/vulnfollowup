package com.vulnfollowup.dto;

import com.vulnfollowup.domain.AssetStatus;
import jakarta.validation.constraints.NotNull;

/** Cuerpo del PATCH /api/assets/{id}/status: activar (ACTIVE) o desactivar (INACTIVE). */
public class AssetStatusRequest {

    @NotNull(message = "El estado es obligatorio")
    private AssetStatus status;

    public AssetStatusRequest() {
    }

    public AssetStatusRequest(AssetStatus status) {
        this.status = status;
    }

    public AssetStatus getStatus() {
        return status;
    }

    public void setStatus(AssetStatus status) {
        this.status = status;
    }
}
