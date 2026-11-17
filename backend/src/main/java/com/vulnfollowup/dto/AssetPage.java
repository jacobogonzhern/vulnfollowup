package com.vulnfollowup.dto;

import java.util.List;

/** Página de activos (schema AssetPage del contrato: PageInfo + content). */
public record AssetPage(
        int page,
        int size,
        long totalElements,
        int totalPages,
        List<AssetResponse> content) {
}
