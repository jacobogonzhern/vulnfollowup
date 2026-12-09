package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Criticality;

import java.time.LocalDate;
import java.util.List;

/** Un proveedor con sus activos y el resultado de la regla DORA (schema Provider del contrato). */
public record ProviderResponse(
        Long id,
        String name,
        String service,
        Criticality criticality,
        String contractRef,
        LocalDate contractEnd,
        LocalDate nextReviewDate,
        String contactName,
        String contactEmail,
        boolean active,
        boolean flagged,
        List<String> flagReasons,
        List<AssetSummary> assets) {
}
