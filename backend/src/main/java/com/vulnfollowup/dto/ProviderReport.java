package com.vulnfollowup.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Informe de vulnerabilidades pendientes de un proveedor (schema ProviderReport del contrato). */
public record ProviderReport(
        ProviderResponse provider,
        boolean flagged,
        List<String> flagReasons,
        List<PendingVulnerability> pending,
        LocalDateTime generatedAt) {
}
