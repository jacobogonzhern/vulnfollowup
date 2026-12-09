package com.vulnfollowup.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Informe de vulnerabilidades pendientes de un proveedor (schema ProviderReport del contrato). */
public class ProviderReport {

    private ProviderResponse provider;
    private boolean flagged;
    private List<String> flagReasons;
    private List<PendingVulnerability> pending;
    private LocalDateTime generatedAt;

    public ProviderReport(ProviderResponse provider, boolean flagged, List<String> flagReasons, List<PendingVulnerability> pending, LocalDateTime generatedAt) {
        this.provider = provider;
        this.flagged = flagged;
        this.flagReasons = flagReasons;
        this.pending = pending;
        this.generatedAt = generatedAt;
    }

    public ProviderResponse getProvider() {
        return provider;
    }

    public boolean isFlagged() {
        return flagged;
    }

    public List<String> getFlagReasons() {
        return flagReasons;
    }

    public List<PendingVulnerability> getPending() {
        return pending;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }
}
