package com.vulnfollowup.service;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.IctProvider;
import com.vulnfollowup.dto.AssetRequest;
import com.vulnfollowup.dto.AssetResponse;

/** Convierte entre la entidad Asset y los DTOs, para que esa lógica esté en un solo sitio. */
final class AssetMapper {

    private AssetMapper() {
    }

    /** Copia los datos del request en la entidad (sirve para crear y para editar). */
    static void copy(AssetRequest request, Asset asset, IctProvider provider) {
        asset.setName(request.name().trim());
        asset.setType(request.type());
        asset.setOwner(request.owner().trim());
        asset.setEnvironment(request.environment());
        asset.setInternetExposed(Boolean.TRUE.equals(request.internetExposed())); // null -> false
        asset.setProvider(provider);
    }

    static AssetResponse toResponse(Asset asset) {
        IctProvider provider = asset.getProvider();
        return new AssetResponse(
                asset.getId(),
                asset.getName(),
                asset.getType(),
                asset.getOwner(),
                asset.getEnvironment(),
                asset.getStatus(),
                asset.isInternetExposed(),
                provider == null ? null : new AssetResponse.ProviderSummary(provider.getId(), provider.getName()),
                asset.getCreatedAt(),
                asset.getUpdatedAt());
    }
}
