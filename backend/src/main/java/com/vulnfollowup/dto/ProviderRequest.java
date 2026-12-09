package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Criticality;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Datos que envía el cliente para crear o editar un proveedor (schema ProviderRequest del contrato). */
public class ProviderRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
    private String name;
    @NotBlank(message = "El servicio es obligatorio")
    @Size(max = 150, message = "El servicio admite como máximo 150 caracteres")
    private String service;
    @NotNull(message = "La criticidad es obligatoria")
    private Criticality criticality;
    @Size(max = 50, message = "La referencia del contrato admite como máximo 50 caracteres")
    private String contractRef;
    private LocalDate contractEnd;
    @NotNull(message = "La fecha de revisión es obligatoria")
    private LocalDate nextReviewDate;
    @Size(max = 100, message = "El nombre del contacto admite como máximo 100 caracteres")
    private String contactName;
    @Email(message = "El email no es válido")
    @Size(max = 120, message = "El email admite como máximo 120 caracteres")
    private String contactEmail;   // Opcional: si no se envía, el proveedor queda activo
    private Boolean active;

    public ProviderRequest() {
    }

    public ProviderRequest(String name, String service, Criticality criticality, String contractRef, LocalDate contractEnd, LocalDate nextReviewDate, String contactName, String contactEmail, Boolean active) {
        this.name = name;
        this.service = service;
        this.criticality = criticality;
        this.contractRef = contractRef;
        this.contractEnd = contractEnd;
        this.nextReviewDate = nextReviewDate;
        this.contactName = contactName;
        this.contactEmail = contactEmail;
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public Criticality getCriticality() {
        return criticality;
    }

    public void setCriticality(Criticality criticality) {
        this.criticality = criticality;
    }

    public String getContractRef() {
        return contractRef;
    }

    public void setContractRef(String contractRef) {
        this.contractRef = contractRef;
    }

    public LocalDate getContractEnd() {
        return contractEnd;
    }

    public void setContractEnd(LocalDate contractEnd) {
        this.contractEnd = contractEnd;
    }

    public LocalDate getNextReviewDate() {
        return nextReviewDate;
    }

    public void setNextReviewDate(LocalDate nextReviewDate) {
        this.nextReviewDate = nextReviewDate;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
