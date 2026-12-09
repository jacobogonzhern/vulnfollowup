package com.vulnfollowup.dto;

import com.vulnfollowup.domain.VulnerabilityStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cambio de estado de una vulnerabilidad (schema StatusChangeRequest del contrato). */
public class StatusChangeRequest {

    @NotNull(message = "El nuevo estado es obligatorio")
    private VulnerabilityStatus status;
    @NotBlank(message = "El comentario es obligatorio")
    private String comment;
    @Size(max = 500, message = "La evidencia admite como máximo 500 caracteres")
    private String evidence;
    @NotNull(message = "La versión es obligatoria")
    private Integer version;

    public StatusChangeRequest() {
    }

    public StatusChangeRequest(VulnerabilityStatus status, String comment, String evidence, Integer version) {
        this.status = status;
        this.comment = comment;
        this.evidence = evidence;
        this.version = version;
    }

    public VulnerabilityStatus getStatus() {
        return status;
    }

    public void setStatus(VulnerabilityStatus status) {
        this.status = status;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getEvidence() {
        return evidence;
    }

    public void setEvidence(String evidence) {
        this.evidence = evidence;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
