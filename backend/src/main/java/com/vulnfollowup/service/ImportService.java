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
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;

/**
 * Importación de vulnerabilidades desde un fichero JSON (A10, CU1).
 *
 * Esta clase NO es transaccional. Orquesta tres cosas, cada una con su propia transacción:
 *   1. guardar el import_job (queda guardado pase lo que pase),
 *   2. validar todo (sin escribir) y, si no hay errores, guardar todo en ImportPersister (@Transactional),
 *   3. actualizar el job con el resultado y escribir la auditoría.
 * Así, si el paso 2 hace rollback, el job sigue ahí con el estado FALLIDA y sus errores.
 */
@Service
public class ImportService {

    /** Máximo de errores que se guardan y se devuelven; el resto se resume en una línea. */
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

    /**
     * Importación EN SEGUNDO PLANO (A13): guarda el job como PENDIENTE, lo encola en el ExecutorService y
     * devuelve al momento. El cliente consulta GET /api/imports/{id} hasta que el estado sea COMPLETADA o FALLIDA.
     */
    public ImportJobResponse startAsync(String fileName, byte[] content, String username) {
        AppUser user = findUser(username);
        ImportJob job = createJob(fileName, user, ImportStatus.PENDIENTE);
        Long jobId = job.getId();
        try {
            executor.execute(() -> runInBackground(jobId, content, user));
        } catch (RejectedExecutionException e) { // el pool ya está parado (la aplicación se está cerrando)
            return finish(job, user, ImportStatus.FALLIDA, 0, 0,
                    List.of("El servidor se está cerrando y no puede aceptar la importación"));
        }
        return ImportJobResponse.from(job, UserSummary.from(user));
    }

    /** Importación SÍNCRONA: devuelve el job ya terminado. La usa la carga inicial, que tiene que esperar el resultado. */
    public ImportJobResponse start(String fileName, byte[] content, String username) {
        AppUser user = findUser(username);
        ImportJob job = createJob(fileName, user, ImportStatus.EN_CURSO);
        return process(job, user, content);
    }

    /** Lo que ejecuta un hilo del pool. Cualquier fallo inesperado deja el job FALLIDA en vez de EN_CURSO para siempre. */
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
        return jobRepository.save(job); // transacción propia: queda guardado aunque la importación falle
    }

    private ImportJobResponse process(ImportJob job, AppUser user, byte[] content) {
        // 1. Leer el fichero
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

        // 2. Validar TODO antes de guardar nada
        Map<String, Asset> assetsByKey = findAssets(records);
        Set<String> existing = existingIdentifiers(records);
        List<String> errors = validator.validate(records, assetsByKey, existing);
        if (!errors.isEmpty()) {
            return finish(job, user, ImportStatus.FALLIDA, records.size(), 0, errors);
        }

        // 3. Guardar todo en una sola transacción (ImportPersister). Si algo falla ahí, no queda nada.
        try {
            int imported = persister.persist(records, assetsByKey, user);
            return finish(job, user, ImportStatus.COMPLETADA, records.size(), imported, List.of());
        } catch (RuntimeException e) {
            return finish(job, user, ImportStatus.FALLIDA, records.size(), 0,
                    List.of("Error al guardar; se ha deshecho la importación y no se ha guardado nada: "
                            + shortMessage(e)));
        }
    }

    @Transactional(readOnly = true) // el usuario del job es LAZY: hace falta la sesión abierta para leerlo
    public ImportJobResponse get(Long id) {
        ImportJob job = jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la importación con id " + id));
        return ImportJobResponse.from(job, UserSummary.from(job.getStartedBy()));
    }

    // ---------------------------------------------------------------- ayudas

    private List<ImportRecordDto> parse(byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("el fichero está vacío");
        }
        return jsonMapper.readValue(content, new TypeReference<List<ImportRecordDto>>() { });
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

    /** Cierra el job con el resultado y escribe la auditoría. Ninguna de las dos cosas está en la transacción de importación. */
    private ImportJobResponse finish(ImportJob job, AppUser user, ImportStatus status, int total, int imported,
                                     List<String> errors) {
        List<String> shown = new ArrayList<>(errors);
        if (shown.size() > MAX_ERRORS) {
            int extra = shown.size() - MAX_ERRORS;
            shown = new ArrayList<>(shown.subList(0, MAX_ERRORS));
            shown.add("… y " + extra + " errores más");
        }
        job.setStatus(status);
        job.setTotalRecords(total);
        job.setImportedRecords(imported);
        job.setErrors(shown.isEmpty() ? null : String.join("\n", shown));
        // Si un fallo inesperado (p. ej. la auditoría) llega aquí por segunda vez, las métricas ya se contaron: no se repiten
        boolean alreadyCounted = job.getFinishedAt() != null;
        job.setFinishedAt(LocalDateTime.now());
        // Las métricas se actualizan ANTES de publicar el estado final: quien vea COMPLETADA ya las ve al día
        if (alreadyCounted) {
            log.warn("El job {} se cierra por segunda vez; las métricas no se cuentan otra vez", job.getId());
        } else if (status == ImportStatus.COMPLETADA) {
            metrics.jobCompleted(imported);
        } else {
            metrics.jobFailed();
        }
        // La auditoría va ANTES de publicar el estado final: quien vea COMPLETADA/FALLIDA ya la encuentra escrita
        auditService.log(user, "IMPORT", "IMPORT_JOB", job.getId(),
                job.getFileName() + ": " + status + ", " + imported + " de " + total + " registros importados"
                        + (errors.isEmpty() ? "" : ", " + errors.size() + " errores"));
        job = jobRepository.save(job);
        return ImportJobResponse.from(job, UserSummary.from(user));
    }

    private String cleanFileName(String fileName) {
        String name = fileName == null || fileName.isBlank() ? "sin-nombre.json" : fileName.trim();
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1); // sin ruta
        return name.length() > 200 ? name.substring(0, 200) : name;
    }

    /** Primera línea del mensaje, acortada: los mensajes de Jackson y de la base de datos pueden ser enormes. */
    private String shortMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage();
        message = message.lines().findFirst().orElse(message);
        return message.length() > 300 ? message.substring(0, 300) + "…" : message;
    }
}
