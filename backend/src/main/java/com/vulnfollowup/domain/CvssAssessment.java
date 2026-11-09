package com.vulnfollowup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Tabla cvss_assessment: valoraciones CVSS de una vulnerabilidad. Solo una es la vigente. */
@Entity
@Table(name = "cvss_assessment")
public class CvssAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vulnerability_id", nullable = false)
    private Vulnerability vulnerability;

    // "3.1" o "4.0". Es un String porque 3.1 no es un nombre válido de enum en Java.
    @Column(name = "cvss_version", nullable = false, length = 3)
    private String cvssVersion;

    @Column(nullable = false, length = 200)
    private String vector;

    // NUMERIC(3,1): por ejemplo 9.8. Para decimales exactos se usa BigDecimal, no double.
    @Column(name = "base_score", nullable = false, precision = 3, scale = 1)
    private BigDecimal baseScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private Severity severity;

    // En la tabla la columna se llama is_current; en Java el campo es "current"
    @Column(name = "is_current", nullable = false)
    private boolean current = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessed_by", nullable = false)
    private AppUser assessedBy;

    @Column(name = "assessed_at", nullable = false)
    private LocalDateTime assessedAt;

    public CvssAssessment() {
    }

    @PrePersist
    void onCreate() {
        if (assessedAt == null) {
            assessedAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }

    public Vulnerability getVulnerability() { return vulnerability; }
    public void setVulnerability(Vulnerability vulnerability) { this.vulnerability = vulnerability; }

    public String getCvssVersion() { return cvssVersion; }
    public void setCvssVersion(String cvssVersion) { this.cvssVersion = cvssVersion; }

    public String getVector() { return vector; }
    public void setVector(String vector) { this.vector = vector; }

    public BigDecimal getBaseScore() { return baseScore; }
    public void setBaseScore(BigDecimal baseScore) { this.baseScore = baseScore; }

    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }

    public boolean isCurrent() { return current; }
    public void setCurrent(boolean current) { this.current = current; }

    public AppUser getAssessedBy() { return assessedBy; }
    public void setAssessedBy(AppUser assessedBy) { this.assessedBy = assessedBy; }

    public LocalDateTime getAssessedAt() { return assessedAt; }
}
