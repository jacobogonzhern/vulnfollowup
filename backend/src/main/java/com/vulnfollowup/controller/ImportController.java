package com.vulnfollowup.controller;

import com.vulnfollowup.dto.ImportJobResponse;
import com.vulnfollowup.exception.ValidationFailedException;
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
 * De momento es síncrona: cuando responde, el job ya está COMPLETADA o FALLIDA. Se devuelve 202 y Location
 * igual que dice el contrato, para que pasarla a segundo plano (A13) no cambie nada para el cliente.
 */
@RestController
@RequestMapping("/api/imports")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Imports", description = "Bulk JSON import")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportJobResponse> start(@RequestParam("file") MultipartFile file,
                                                   Authentication authentication) throws IOException {
        if (file.isEmpty()) {
            throw new ValidationFailedException("file", "El fichero está vacío");
        }
        ImportJobResponse job = importService.start(file.getOriginalFilename(), file.getBytes(),
                authentication.getName());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(job.id()).toUri();
        return ResponseEntity.accepted().location(location).body(job);
    }

    @GetMapping("/{id}")
    public ImportJobResponse get(@PathVariable Long id) {
        return importService.get(id);
    }
}
