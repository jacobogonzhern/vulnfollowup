package com.vulnfollowup.controller;

import com.vulnfollowup.domain.AssetStatus;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Environment;
import com.vulnfollowup.dto.AssetPage;
import com.vulnfollowup.dto.AssetRequest;
import com.vulnfollowup.dto.AssetResponse;
import com.vulnfollowup.dto.AssetStatusRequest;
import com.vulnfollowup.service.AssetService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Endpoints de activos, tal como están en el contrato de la A06.
 * Lectura: ADMIN, ANALYST y VIEWER. Escritura: solo ADMIN y ANALYST (@PreAuthorize).
 * No hay DELETE: los activos solo se desactivan.
 */
@RestController
@RequestMapping("/api/assets")
@Tag(name = "Assets", description = "Asset management")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    public AssetPage list(@RequestParam(required = false) AssetType type,
                          @RequestParam(required = false) Environment environment,
                          @RequestParam(required = false) AssetStatus status,
                          @RequestParam(required = false) Long providerId,
                          @RequestParam(required = false) String search,
                          @ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return assetService.list(type, environment, status, providerId, search, pageable);
    }

    @GetMapping("/{id}")
    public AssetResponse get(@PathVariable Long id) {
        return assetService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public ResponseEntity<AssetResponse> create(@Valid @RequestBody AssetRequest request) {
        AssetResponse created = assetService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public AssetResponse update(@PathVariable Long id, @Valid @RequestBody AssetRequest request) {
        return assetService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'ANALYST')")
    public AssetResponse changeStatus(@PathVariable Long id, @Valid @RequestBody AssetStatusRequest request) {
        return assetService.changeStatus(id, request.getStatus());
    }
}
