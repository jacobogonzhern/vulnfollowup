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
public record AssetRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
        String name,

        @NotNull(message = "El tipo es obligatorio")
        AssetType type,

        @NotBlank(message = "El responsable es obligatorio")
        @Size(max = 100, message = "El responsable admite como máximo 100 caracteres")
        String owner,

        @NotNull(message = "El entorno es obligatorio")
        Environment environment,

        // Opcional: si no se envía, el activo no está expuesto a Internet
        Boolean internetExposed,

        // Opcional: si viene relleno, el proveedor tiene que existir
        Long providerId) {
}
