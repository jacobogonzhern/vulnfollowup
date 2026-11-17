package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.Environment;

/** Resumen de un activo dentro de una vulnerabilidad (schema AssetSummary del contrato). */
public record AssetSummary(Long id, String name, Environment environment) {

    public static AssetSummary from(Asset asset) {
        return new AssetSummary(asset.getId(), asset.getName(), asset.getEnvironment());
    }
}
