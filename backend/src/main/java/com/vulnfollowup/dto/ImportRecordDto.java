package com.vulnfollowup.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Un elemento del fichero JSON de importación (schema ImportRecord del contrato).
 * Las fechas y los valores fijos (versión CVSS, severidad, estado) llegan como texto a propósito:
 * si no son válidos, el error se informa con el número de registro en lugar de tumbar el fichero entero.
 */
public class ImportRecordDto {

    private String identifier;
    private String title;
    private String description;
    private String publishedDate;
    private List<String> assetNames;
    private String cvssVersion;
    private String vector;
    private BigDecimal baseScore;
    private String severity;
    private String status;
    private List<String> references;

    public ImportRecordDto() {
    }

    public ImportRecordDto(String identifier, String title, String description, String publishedDate, List<String> assetNames, String cvssVersion, String vector, BigDecimal baseScore, String severity, String status, List<String> references) {
        this.identifier = identifier;
        this.title = title;
        this.description = description;
        this.publishedDate = publishedDate;
        this.assetNames = assetNames;
        this.cvssVersion = cvssVersion;
        this.vector = vector;
        this.baseScore = baseScore;
        this.severity = severity;
        this.status = status;
        this.references = references;
    }

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPublishedDate() {
        return publishedDate;
    }

    public void setPublishedDate(String publishedDate) {
        this.publishedDate = publishedDate;
    }

    public List<String> getAssetNames() {
        return assetNames;
    }

    public void setAssetNames(List<String> assetNames) {
        this.assetNames = assetNames;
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

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<String> getReferences() {
        return references;
    }

    public void setReferences(List<String> references) {
        this.references = references;
    }
}
