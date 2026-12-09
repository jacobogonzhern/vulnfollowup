package com.vulnfollowup.controller;

import com.vulnfollowup.dto.ImportJobResponse;
import com.vulnfollowup.exception.ValidationFailedException;
import com.vulnfollowup.service.ImportMetrics;
import com.vulnfollowup.service.ImportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.URI;

/**
 * Importación de vulnerabilidades desde un fichero JSON (A10). Solo ADMIN.
 * Asíncrona (A13): responde 202 con el job PENDIENTE y un hilo del ExecutorService lo procesa; el cliente consulta
 * GET /api/imports/{id} (Location) hasta que el estado sea COMPLETADA o FALLIDA.
 */
@RestController
@RequestMapping("/api/imports")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Imports", description = "Bulk JSON import")
public class ImportController {

    private final ImportService importService;
    private final ImportMetrics importMetrics;

    public ImportController(ImportService importService, ImportMetrics importMetrics) {
        this.importMetrics = importMetrics;
        this.importService = importService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportJobResponse> start(@RequestParam("file") MultipartFile file,
                                                   Authentication authentication) throws IOException {
        if (file.isEmpty()) {
            throw new ValidationFailedException("file", "El fichero está vacío");
        }
        ImportJobResponse job = importService.startAsync(file.getOriginalFilename(), file.getBytes(),
                authentication.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(job.getId()).toUri();
        return ResponseEntity.accepted().location(location).body(job);
    }

    @GetMapping("/{id}")
    public ImportJobResponse get(@PathVariable Long id) {
        return importService.get(id);
    }

    /** Contadores de todas las importaciones desde que arrancó el servidor (recurso compartido, A14). */
    @GetMapping("/stats")
    public ImportMetrics.Snapshot stats() {
        return importMetrics.snapshot();
    }
}
