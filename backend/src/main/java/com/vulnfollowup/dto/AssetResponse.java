package com.vulnfollowup.dto;

import com.vulnfollowup.domain.AssetStatus;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Environment;

import java.time.LocalDateTime;

/** Activo tal como lo devuelve la API (schema Asset del contrato A06). Nunca se devuelve la entidad JPA. */
public class AssetResponse {

    private Long id;
    private String name;
    private AssetType type;
    private String owner;
    private Environment environment;
    private AssetStatus status;
    private boolean internetExposed;
    private ProviderSummary provider;   // null si el activo no tiene proveedor
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public AssetResponse(Long id, String name, AssetType type, String owner, Environment environment, AssetStatus status, boolean internetExposed, ProviderSummary provider, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.owner = owner;
        this.environment = environment;
        this.status = status;
        this.internetExposed = internetExposed;
        this.provider = provider;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public AssetType getType() {
        return type;
    }

    public String getOwner() {
        return owner;
    }

    public Environment getEnvironment() {
        return environment;
    }

    public AssetStatus getStatus() {
        return status;
    }

    public boolean isInternetExposed() {
        return internetExposed;
    }

    public ProviderSummary getProvider() {
        return provider;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** Resumen del proveedor (schema ProviderSummary del contrato). */
    public static class ProviderSummary {

        private Long id;
        private String name;

        public ProviderSummary(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        public Long getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }
}
