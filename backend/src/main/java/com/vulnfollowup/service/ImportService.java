package com.vulnfollowup.service;

import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.ImportJob;
import com.vulnfollowup.domain.ImportStatus;
import com.vulnfollowup.dto.ImportJobResponse;
import com.vulnfollowup.dto.ImportRecordDto;
import com.vulnfollowup.dto.UserSummary;
import com.vulnfollowup.exception.ResourceNotFoundException;
import com.vulnfollowup.repository.AppUserRepository;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.ImportJobRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;
import com.vulnfollowup.config.ImportExecutorConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;

// Importa vulnerabilidades desde un fichero JSON
@Service
public class ImportService {

    static final int MAX_ERRORS = 200;

    private static final Logger log = LoggerFactory.getLogger(ImportService.class);

    private final ImportJobRepository jobRepository;
    private final AppUserRepository appUserRepository;
    private final AssetRepository assetRepository;
    private final VulnerabilityRepository vulnerabilityRepository;
    private final ImportValidator validator;
    private final ImportPersister persister;
    private final AuditService auditService;
    private final JsonMapper jsonMapper;
    private final ExecutorService executor;
    private final ImportMetrics metrics;

    public ImportService(ImportJobRepository jobRepository, AppUserRepository appUserRepository,
                         AssetRepository assetRepository, VulnerabilityRepository vulnerabilityRepository,
                         ImportValidator validator, ImportPersister persister, AuditService auditService,
                         JsonMapper jsonMapper, @Qualifier(ImportExecutorConfig.IMPORT_EXECUTOR) ExecutorService executor,
                         ImportMetrics metrics) {
        this.jobRepository = jobRepository;
        this.appUserRepository = appUserRepository;
        this.assetRepository = assetRepository;
        this.vulnerabilityRepository = vulnerabilityRepository;
        this.validator = validator;
        this.persister = persister;
        this.auditService = auditService;
        this.jsonMapper = jsonMapper;
        this.executor = executor;
        this.metrics = metrics;
    }

    // Importa en segundo plano
    public ImportJobResponse startAsync(String fileName, byte[] content, String username) {
        AppUser user = findUser(username);
        ImportJob job = createJob(fileName, user, ImportStatus.PENDIENTE);
        Long jobId = job.getId();
        try {
            executor.execute(() -> runInBackground(jobId, content, user));
        } catch (RejectedExecutionException e) {
            return finish(job, user, ImportStatus.FALLIDA, 0, 0,
                    List.of("El servidor se está cerrando y no puede aceptar la importación"));
        }
        return ImportJobResponse.from(job, UserSummary.from(user));
    }

    // Importa y espera a que termine
    public ImportJobResponse start(String fileName, byte[] content, String username) {
        AppUser user = findUser(username);
        ImportJob job = createJob(fileName, user, ImportStatus.EN_CURSO);
        return process(job, user, content);
    }

    private void runInBackground(Long jobId, byte[] content, AppUser user) {
        ImportJob job = jobRepository.findById(jobId).orElse(null);
        if (job == null) {
            return;
        }
        try {
            job.setStatus(ImportStatus.EN_CURSO);
            job = jobRepository.save(job);
            process(job, user, content);
        } catch (RuntimeException e) {
            log.error("Fallo inesperado en la importación {}", jobId, e);
            finish(job, user, ImportStatus.FALLIDA, 0, 0, List.of("Error inesperado: " + shortMessage(e)));
        }
    }

    private AppUser findUser(String username) {
        return appUserRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el usuario " + username));
    }

    private ImportJob createJob(String fileName, AppUser user, ImportStatus status) {
        ImportJob job = new ImportJob();
        job.setFileName(cleanFileName(fileName));
        job.setStatus(status);
        job.setStartedBy(user);
        metrics.jobQueued();
        return jobRepository.save(job);
    }

    private ImportJobResponse process(ImportJob job, AppUser user, byte[] content) {
        List<ImportRecordDto> records;
        try {
            records = parse(content);
        } catch (RuntimeException e) {
            return finish(job, user, ImportStatus.FALLIDA, 0, 0,
                    List.of("El fichero no es un JSON válido con una lista de registros: " + shortMessage(e)));
        }
        if (records.isEmpty()) {
            return finish(job, user, ImportStatus.FALLIDA, 0, 0, List.of("El fichero no contiene ningún registro"));
        }

        // Primero se valida todo y luego se guarda
        Map<String, Asset> assetsByKey = findAssets(records);
        Set<String> existing = existingIdentifiers(records);
        List<String> errors = validator.validate(records, assetsByKey, existing);
        if (!errors.isEmpty()) {
            return finish(job, user, ImportStatus.FALLIDA, records.size(), 0, errors);
        }

        try {
            int imported = persister.persist(records, assetsByKey, user);
            return finish(job, user, ImportStatus.COMPLETADA, records.size(), imported, List.of());
        } catch (RuntimeException e) {
            return finish(job, user, ImportStatus.FALLIDA, records.size(), 0,
                    List.of("Error al guardar; se ha deshecho la importación y no se ha guardado nada: "
                            + shortMessage(e)));
        }
    }

    @Transactional(readOnly = true)
    public ImportJobResponse get(Long id) {
        ImportJob job = jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la importación con id " + id));
        return ImportJobResponse.from(job, UserSummary.from(job.getStartedBy()));
    }
    private List<ImportRecordDto> parse(byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("el fichero está vacío");
        }
        return Arrays.asList(jsonMapper.readValue(content, ImportRecordDto[].class));
    }

    private Map<String, Asset> findAssets(List<ImportRecordDto> records) {
        Set<String> names = new LinkedHashSet<>();
        for (ImportRecordDto record : records) {
            if (record != null && record.getAssetNames() != null) {
                for (String name : record.getAssetNames()) {
                    if (name != null && !name.isBlank()) {
                        names.add(name.trim());
                    }
                }
            }
        }
        Map<String, Asset> byKey = new HashMap<>();
        if (!names.isEmpty()) {
            for (Asset asset : assetRepository.findByNameInIgnoreCase(names)) {
                byKey.put(ImportValidator.assetKey(asset.getName()), asset);
            }
        }
        return byKey;
    }

    private Set<String> existingIdentifiers(List<ImportRecordDto> records) {
        Set<String> ids = new LinkedHashSet<>();
        for (ImportRecordDto record : records) {
            if (record != null && record.getIdentifier() != null && !record.getIdentifier().isBlank()) {
                ids.add(record.getIdentifier().trim());
            }
        }
        return ids.isEmpty() ? Set.of() : vulnerabilityRepository.findExistingIdentifiers(ids);
    }

    private ImportJobResponse finish(ImportJob job, AppUser user, ImportStatus status, int total, int imported,
                                     List<String> errors) {
        job.setStatus(status);
        job.setTotalRecords(total);
        job.setImportedRecords(imported);
        job.setErrors(joinErrors(errors));
        boolean alreadyCounted = job.getFinishedAt() != null;
        job.setFinishedAt(LocalDateTime.now());
        if (alreadyCounted) {
            log.warn("El job {} se cierra por segunda vez; las métricas no se cuentan otra vez", job.getId());
        } else if (status == ImportStatus.COMPLETADA) {
            metrics.jobCompleted(imported);
        } else {
            metrics.jobFailed();
        }
        auditService.log(user, "IMPORT", "IMPORT_JOB", job.getId(),
                job.getFileName() + ": " + status + ", " + imported + " de " + total + " registros importados"
                        + (errors.isEmpty() ? "" : ", " + errors.size() + " errores"));
        job = jobRepository.save(job);
        return ImportJobResponse.from(job, UserSummary.from(user));
    }

    private String joinErrors(List<String> errors) {
        if (errors.isEmpty()) {
            return null;
        }
        if (errors.size() <= MAX_ERRORS) {
            return String.join("\n", errors);
        }
        int extra = errors.size() - MAX_ERRORS;
        return String.join("\n", errors.subList(0, MAX_ERRORS)) + "\n… y " + extra + " errores más";
    }

    private String cleanFileName(String fileName) {
        String name = fileName == null || fileName.isBlank() ? "sin-nombre.json" : fileName.trim();
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        return name.length() > 200 ? name.substring(0, 200) : name;
    }

    private String shortMessage(Throwable error) {
        while (error.getCause() != null && error.getCause() != error) {
            error = error.getCause();
        }
        String message = error.getMessage();
        if (message == null) {
            return error.getClass().getSimpleName();
        }
        message = message.split("\n")[0].trim();
        if (message.length() > 300) {
            return message.substring(0, 300) + "…";
        }
        return message;
    }
}
