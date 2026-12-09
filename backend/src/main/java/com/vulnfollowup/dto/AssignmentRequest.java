package com.vulnfollowup.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Responsable y fecha objetivo (schema AssignmentRequest del contrato).
 * assigneeId = null quita el responsable. targetDate es opcional.
 */
public class AssignmentRequest {

    private Long assigneeId;
    private LocalDate targetDate;
    @NotNull(message = "La versión es obligatoria")
    private Integer version;

    public AssignmentRequest() {
    }

    public AssignmentRequest(Long assigneeId, LocalDate targetDate, Integer version) {
        this.assigneeId = assigneeId;
        this.targetDate = targetDate;
        this.version = version;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
