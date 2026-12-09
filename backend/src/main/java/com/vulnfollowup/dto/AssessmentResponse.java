package com.vulnfollowup.dto;

import com.vulnfollowup.domain.CvssAssessment;
import com.vulnfollowup.domain.Severity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Valoración CVSS tal como la devuelve la API (schema Assessment del contrato). */
public class AssessmentResponse {

    private Long id;
    private String cvssVersion;
    private String vector;
    private BigDecimal baseScore;
    private Severity severity;
    private boolean current;
    private UserSummary assessedBy;
    private LocalDateTime assessedAt;

    public AssessmentResponse(Long id, String cvssVersion, String vector, BigDecimal baseScore, Severity severity, boolean current, UserSummary assessedBy, LocalDateTime assessedAt) {
        this.id = id;
        this.cvssVersion = cvssVersion;
        this.vector = vector;
        this.baseScore = baseScore;
        this.severity = severity;
        this.current = current;
        this.assessedBy = assessedBy;
        this.assessedAt = assessedAt;
    }

    public Long getId() {
        return id;
    }

    public String getCvssVersion() {
        return cvssVersion;
    }

    public String getVector() {
        return vector;
    }

    public BigDecimal getBaseScore() {
        return baseScore;
    }

    public Severity getSeverity() {
        return severity;
    }

    public boolean isCurrent() {
        return current;
    }

    public UserSummary getAssessedBy() {
        return assessedBy;
    }

    public LocalDateTime getAssessedAt() {
        return assessedAt;
    }

    public static AssessmentResponse from(CvssAssessment a) {
        return a == null ? null : new AssessmentResponse(a.getId(), a.getCvssVersion(), a.getVector(),
                a.getBaseScore(), a.getSeverity(), a.isCurrent(), UserSummary.from(a.getAssessedBy()),
                a.getAssessedAt());
    }
}
