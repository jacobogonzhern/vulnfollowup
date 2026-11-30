package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.VulnerabilityStatus;

import java.util.Map;

/** Métricas del dashboard (schema DashboardSummary del contrato). */
public record DashboardSummary(
        long total,
        Map<Severity, Long> bySeverity,
        Map<VulnerabilityStatus, Long> byStatus,
        long overdue,
        long flaggedProviders) {
}
