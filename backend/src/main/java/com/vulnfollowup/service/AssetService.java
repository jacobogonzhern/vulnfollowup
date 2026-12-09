package com.vulnfollowup.service;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.AssetStatus;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Environment;
import com.vulnfollowup.domain.IctProvider;
import com.vulnfollowup.dto.AssetPage;
import com.vulnfollowup.dto.AssetRequest;
import com.vulnfollowup.dto.AssetResponse;
import com.vulnfollowup.exception.DuplicateResourceException;
import com.vulnfollowup.exception.InvalidReferenceException;
import com.vulnfollowup.exception.ResourceNotFoundException;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.IctProviderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Lógica de negocio de los activos: nombre único, proveedor existente, estado inicial y desactivación.
 * Los activos nunca se borran: se desactivan para conservar el historial de vulnerabilidades.
 */
@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final IctProviderRepository providerRepository;

    public AssetService(AssetRepository assetRepository, IctProviderRepository providerRepository) {
        this.assetRepository = assetRepository;
        this.providerRepository = providerRepository;
    }

    @Transactional(readOnly = true)
    public AssetPage list(AssetType type, Environment environment, AssetStatus status,
                          Long providerId, String search, Pageable pageable) {
        String text = null;
        if (search != null && !search.isBlank()) {
            text = "%" + search.trim().toLowerCase() + "%";
        }
        Page<Asset> page = assetRepository.search(type, environment, status, providerId, text, pageable);
        return new AssetPage(page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(),
                toResponses(page.getContent()));
    }

    private List<AssetResponse> toResponses(List<Asset> assets) {
        List<AssetResponse> result = new ArrayList<>();
        for (Asset asset : assets) {
            result.add(AssetMapper.toResponse(asset));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public AssetResponse get(Long id) {
        return AssetMapper.toResponse(find(id));
    }

    @Transactional
    public AssetResponse create(AssetRequest request) {
        checkNameIsFree(request.getName().trim(), null);
        Asset asset = new Asset(); // nace ACTIVE: es el valor por defecto de la entidad
        AssetMapper.copy(request, asset, findProvider(request.getProviderId()));
        return AssetMapper.toResponse(assetRepository.saveAndFlush(asset));
    }

    @Transactional
    public AssetResponse update(Long id, AssetRequest request) {
        Asset asset = find(id);
        checkNameIsFree(request.getName().trim(), id);
        AssetMapper.copy(request, asset, findProvider(request.getProviderId()));
        // saveAndFlush fuerza el UPDATE ahora: así @PreUpdate pone updatedAt antes de montar la respuesta
        return AssetMapper.toResponse(assetRepository.saveAndFlush(asset));
    }

    @Transactional
    public AssetResponse changeStatus(Long id, AssetStatus status) {
        Asset asset = find(id);
        asset.setStatus(status);
        return AssetMapper.toResponse(assetRepository.saveAndFlush(asset));
    }

    private Asset find(Long id) {
        return assetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el activo con id " + id));
    }

    /** excludeId es el activo que se está editando (null al crear), para que no choque consigo mismo. */
    private void checkNameIsFree(String name, Long excludeId) {
        boolean taken = excludeId == null
                ? assetRepository.existsByNameIgnoreCase(name)
                : assetRepository.existsByNameIgnoreCaseAndIdNot(name, excludeId);
        if (taken) {
            throw new DuplicateResourceException("Ya existe un activo con el nombre " + name);
        }
    }

    private IctProvider findProvider(Long providerId) {
        if (providerId == null) {
            return null;
        }
        return providerRepository.findById(providerId).orElseThrow(() ->
                new InvalidReferenceException("providerId", "No existe el proveedor con id " + providerId));
    }
}
