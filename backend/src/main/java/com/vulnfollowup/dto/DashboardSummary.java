package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.VulnerabilityStatus;

import java.util.Map;

/** Métricas del dashboard (schema DashboardSummary del contrato). */
public class DashboardSummary {

    private long total;
    private Map<Severity, Long> bySeverity;
    private Map<VulnerabilityStatus, Long> byStatus;
    private long overdue;
    private long flaggedProviders;

    public DashboardSummary(long total, Map<Severity, Long> bySeverity, Map<VulnerabilityStatus, Long> byStatus, long overdue, long flaggedProviders) {
        this.total = total;
        this.bySeverity = bySeverity;
        this.byStatus = byStatus;
        this.overdue = overdue;
        this.flaggedProviders = flaggedProviders;
    }

    public long getTotal() {
        return total;
    }

    public Map<Severity, Long> getBySeverity() {
        return bySeverity;
    }

    public Map<VulnerabilityStatus, Long> getByStatus() {
        return byStatus;
    }

    public long getOverdue() {
        return overdue;
    }

    public long getFlaggedProviders() {
        return flaggedProviders;
    }
}
