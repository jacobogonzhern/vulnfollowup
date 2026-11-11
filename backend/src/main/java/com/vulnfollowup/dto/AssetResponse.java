package com.vulnfollowup.dto;

import com.vulnfollowup.domain.AssetStatus;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Environment;

import java.time.LocalDateTime;

/** Activo tal como lo devuelve la API (schema Asset del contrato A06). Nunca se devuelve la entidad JPA. */
public record AssetResponse(
        Long id,
        String name,
        AssetType type,
        String owner,
        Environment environment,
        AssetStatus status,
        boolean internetExposed,
        ProviderSummary provider,   // null si el activo no tiene proveedor
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    /** Resumen del proveedor (schema ProviderSummary del contrato). */
    public record ProviderSummary(Long id, String name) {
    }
}
