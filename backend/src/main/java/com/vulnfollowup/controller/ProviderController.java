package com.vulnfollowup.controller;

import com.vulnfollowup.domain.Criticality;
import com.vulnfollowup.dto.ProviderReport;
import com.vulnfollowup.dto.ProviderRequest;
import com.vulnfollowup.dto.ProviderResponse;
import com.vulnfollowup.service.ProviderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Endpoints de proveedores TIC, tal como están en el contrato de la A06.
 * Lectura: ADMIN, ANALYST y VIEWER. Alta y edición: solo ADMIN.
 */
@RestController
@RequestMapping("/api/providers")
@Tag(name = "ICT Providers", description = "ICT providers register required by DORA")
public class ProviderController {

    private final ProviderService providerService;

    public ProviderController(ProviderService providerService) {
        this.providerService = providerService;
    }

    @GetMapping
    public List<ProviderResponse> list(@RequestParam(required = false) Criticality criticality,
                                       @RequestParam(required = false) Boolean flagged) {
        return providerService.list(criticality, flagged);
    }

    @GetMapping("/{id}")
    public ProviderResponse get(@PathVariable Long id) {
        return providerService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProviderResponse> create(@Valid @RequestBody ProviderRequest request) {
        ProviderResponse created = providerService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProviderResponse update(@PathVariable Long id, @Valid @RequestBody ProviderRequest request) {
        return providerService.update(id, request);
    }

    @GetMapping("/{id}/report")
    public ProviderReport report(@PathVariable Long id) {
        return providerService.report(id);
    }
}
