package com.vulnfollowup.dto;

import com.vulnfollowup.domain.ImportJob;
import com.vulnfollowup.domain.ImportStatus;

import java.time.LocalDateTime;
import java.util.List;

/** Schema ImportJob del contrato. errors es una lista de mensajes del tipo «Registro 7: …». */
public class ImportJobResponse {

    private Long id;
    private String fileName;
    private ImportStatus status;
    private Integer totalRecords;
    private Integer importedRecords;
    private List<String> errors;
    private UserSummary startedBy;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;

    public ImportJobResponse(Long id, String fileName, ImportStatus status, Integer totalRecords, Integer importedRecords, List<String> errors, UserSummary startedBy, LocalDateTime startedAt, LocalDateTime finishedAt) {
        this.id = id;
        this.fileName = fileName;
        this.status = status;
        this.totalRecords = totalRecords;
        this.importedRecords = importedRecords;
        this.errors = errors;
        this.startedBy = startedBy;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
    }

    public Long getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public ImportStatus getStatus() {
        return status;
    }

    public Integer getTotalRecords() {
        return totalRecords;
    }

    public Integer getImportedRecords() {
        return importedRecords;
    }

    public List<String> getErrors() {
        return errors;
    }

    public UserSummary getStartedBy() {
        return startedBy;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    /** El usuario se pasa aparte porque en el job es LAZY y esto se llama fuera de una transacción. */
    public static ImportJobResponse from(ImportJob job, UserSummary startedBy) {
        List<String> errors = job.getErrors() == null || job.getErrors().isBlank()
                ? List.of()
                : List.of(job.getErrors().split("\n"));
        return new ImportJobResponse(job.getId(), job.getFileName(), job.getStatus(), job.getTotalRecords(),
                job.getImportedRecords(), errors, startedBy, job.getStartedAt(), job.getFinishedAt());
    }
}
