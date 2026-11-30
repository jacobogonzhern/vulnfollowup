package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Criticality;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Datos que envía el cliente para crear o editar un proveedor (schema ProviderRequest del contrato). */
public record ProviderRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
        String name,

        @NotBlank(message = "El servicio es obligatorio")
        @Size(max = 150, message = "El servicio admite como máximo 150 caracteres")
        String service,

        @NotNull(message = "La criticidad es obligatoria")
        Criticality criticality,

        @Size(max = 50, message = "La referencia del contrato admite como máximo 50 caracteres")
        String contractRef,

        LocalDate contractEnd,

        @NotNull(message = "La fecha de revisión es obligatoria")
        LocalDate nextReviewDate,

        @Size(max = 100, message = "El nombre del contacto admite como máximo 100 caracteres")
        String contactName,

        @Email(message = "El email no es válido")
        @Size(max = 120, message = "El email admite como máximo 120 caracteres")
        String contactEmail,

        // Opcional: si no se envía, el proveedor queda activo
        Boolean active) {
}
