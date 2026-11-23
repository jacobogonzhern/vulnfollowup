package com.vulnfollowup.dto;

import com.vulnfollowup.domain.ImportJob;
import com.vulnfollowup.domain.ImportStatus;

import java.time.LocalDateTime;
import java.util.List;

/** Schema ImportJob del contrato. errors es una lista de mensajes del tipo «Registro 7: …». */
public record ImportJobResponse(
        Long id,
        String fileName,
        ImportStatus status,
        Integer totalRecords,
        Integer importedRecords,
        List<String> errors,
        UserSummary startedBy,
        LocalDateTime startedAt,
        LocalDateTime finishedAt) {

    /** El usuario se pasa aparte porque en el job es LAZY y esto se llama fuera de una transacción. */
    public static ImportJobResponse from(ImportJob job, UserSummary startedBy) {
        List<String> errors = job.getErrors() == null || job.getErrors().isBlank()
                ? List.of()
                : List.of(job.getErrors().split("\n"));
        return new ImportJobResponse(job.getId(), job.getFileName(), job.getStatus(), job.getTotalRecords(),
                job.getImportedRecords(), errors, startedBy, job.getStartedAt(), job.getFinishedAt());
    }
}
