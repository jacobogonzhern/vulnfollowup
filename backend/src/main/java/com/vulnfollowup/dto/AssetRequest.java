package com.vulnfollowup.dto;

import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Environment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos que envía el cliente para crear o editar un activo (schema AssetRequest del contrato A06).
 * No incluye id, estado ni fechas: los pone el servidor, así el cliente no puede falsearlos.
 */
public class AssetRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
    private String name;
    @NotNull(message = "El tipo es obligatorio")
    private AssetType type;
    @NotBlank(message = "El responsable es obligatorio")
    @Size(max = 100, message = "El responsable admite como máximo 100 caracteres")
    private String owner;
    @NotNull(message = "El entorno es obligatorio")
    private Environment environment;   // Opcional: si no se envía, el activo no está expuesto a Internet
    private Boolean internetExposed;   // Opcional: si viene relleno, el proveedor tiene que existir
    private Long providerId;

    public AssetRequest() {
    }

    public AssetRequest(String name, AssetType type, String owner, Environment environment, Boolean internetExposed, Long providerId) {
        this.name = name;
        this.type = type;
        this.owner = owner;
        this.environment = environment;
        this.internetExposed = internetExposed;
        this.providerId = providerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AssetType getType() {
        return type;
    }

    public void setType(AssetType type) {
        this.type = type;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public Environment getEnvironment() {
        return environment;
    }

    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    public Boolean getInternetExposed() {
        return internetExposed;
    }

    public void setInternetExposed(Boolean internetExposed) {
        this.internetExposed = internetExposed;
    }

    public Long getProviderId() {
        return providerId;
    }

    public void setProviderId(Long providerId) {
        this.providerId = providerId;
    }
}
