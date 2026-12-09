package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.Environment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Resumen de un activo dentro de una vulnerabilidad (schema AssetSummary del contrato). */
public record AssetSummary(Long id, String name, Environment environment) {

    public static AssetSummary from(Asset asset) {
        return new AssetSummary(asset.getId(), asset.getName(), asset.getEnvironment());
    }

    /** Los resúmenes de una lista de activos, en el mismo orden. */
    public static List<AssetSummary> listOf(List<Asset> assets) {
        List<AssetSummary> result = new ArrayList<>();
        for (Asset asset : assets) {
            result.add(from(asset));
        }
        return result;
    }

    /** Los resúmenes de un conjunto de activos, ordenados por id. */
    public static List<AssetSummary> sortedById(Set<Asset> assets) {
        List<Asset> sorted = new ArrayList<>(assets);
        sorted.sort(Comparator.comparing(Asset::getId));
        return listOf(sorted);
    }
}
