package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Valoración CVSS Base que envía el cliente (schema AssessmentRequest del contrato).
 * Aquí solo se comprueba que los campos vengan; que sean coherentes entre sí lo decide CvssValidator.
 */
public class AssessmentRequest {

    @NotBlank(message = "La versión CVSS es obligatoria")
    private String cvssVersion;
    @NotBlank(message = "El vector CVSS es obligatorio")
    @Size(max = 200, message = "El vector admite como máximo 200 caracteres")
    private String vector;
    @NotNull(message = "La puntuación base es obligatoria")
    private BigDecimal baseScore;
    @NotNull(message = "La severidad es obligatoria")
    private Severity severity;

    public AssessmentRequest() {
    }

    public AssessmentRequest(String cvssVersion, String vector, BigDecimal baseScore, Severity severity) {
        this.cvssVersion = cvssVersion;
        this.vector = vector;
        this.baseScore = baseScore;
        this.severity = severity;
    }

    public String getCvssVersion() {
        return cvssVersion;
    }

    public void setCvssVersion(String cvssVersion) {
        this.cvssVersion = cvssVersion;
    }

    public String getVector() {
        return vector;
    }

    public void setVector(String vector) {
        this.vector = vector;
    }

    public BigDecimal getBaseScore() {
        return baseScore;
    }

    public void setBaseScore(BigDecimal baseScore) {
        this.baseScore = baseScore;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }
}
