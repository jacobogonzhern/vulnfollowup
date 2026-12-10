package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.Environment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class AssetSummary {

    private Long id;
    private String name;
    private Environment environment;

    public AssetSummary(Long id, String name, Environment environment) {
        this.id = id;
        this.name = name;
        this.environment = environment;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Environment getEnvironment() {
        return environment;
    }

    public static AssetSummary from(Asset asset) {
        return new AssetSummary(asset.getId(), asset.getName(), asset.getEnvironment());
    }

    public static List<AssetSummary> listOf(List<Asset> assets) {
        List<AssetSummary> result = new ArrayList<>();
        for (Asset asset : assets) {
            result.add(from(asset));
        }
        return result;
    }

    public static List<AssetSummary> sortedById(Set<Asset> assets) {
        List<Asset> sorted = new ArrayList<>(assets);
        sorted.sort(Comparator.comparing(Asset::getId));
        return listOf(sorted);
    }
}
