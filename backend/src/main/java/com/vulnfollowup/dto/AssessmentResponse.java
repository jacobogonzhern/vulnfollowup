package com.vulnfollowup.dto;

import com.vulnfollowup.domain.CvssAssessment;
import com.vulnfollowup.domain.Severity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Valoración CVSS tal como la devuelve la API (schema Assessment del contrato). */
public record AssessmentResponse(
        Long id,
        String cvssVersion,
        String vector,
        BigDecimal baseScore,
        Severity severity,
        boolean current,
        UserSummary assessedBy,
        LocalDateTime assessedAt) {

    public static AssessmentResponse from(CvssAssessment a) {
        return a == null ? null : new AssessmentResponse(a.getId(), a.getCvssVersion(), a.getVector(),
                a.getBaseScore(), a.getSeverity(), a.isCurrent(), UserSummary.from(a.getAssessedBy()),
                a.getAssessedAt());
    }
}
