package com.vulnfollowup.dto;

import com.vulnfollowup.domain.Criticality;

import java.time.LocalDate;
import java.util.List;

/** Un proveedor con sus activos y el resultado de la regla DORA (schema Provider del contrato). */
public class ProviderResponse {

    private Long id;
    private String name;
    private String service;
    private Criticality criticality;
    private String contractRef;
    private LocalDate contractEnd;
    private LocalDate nextReviewDate;
    private String contactName;
    private String contactEmail;
    private boolean active;
    private boolean flagged;
    private List<String> flagReasons;
    private List<AssetSummary> assets;

    public ProviderResponse(Long id, String name, String service, Criticality criticality, String contractRef, LocalDate contractEnd, LocalDate nextReviewDate, String contactName, String contactEmail, boolean active, boolean flagged, List<String> flagReasons, List<AssetSummary> assets) {
        this.id = id;
        this.name = name;
        this.service = service;
        this.criticality = criticality;
        this.contractRef = contractRef;
        this.contractEnd = contractEnd;
        this.nextReviewDate = nextReviewDate;
        this.contactName = contactName;
        this.contactEmail = contactEmail;
        this.active = active;
        this.flagged = flagged;
        this.flagReasons = flagReasons;
        this.assets = assets;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getService() {
        return service;
    }

    public Criticality getCriticality() {
        return criticality;
    }

    public String getContractRef() {
        return contractRef;
    }

    public LocalDate getContractEnd() {
        return contractEnd;
    }

    public LocalDate getNextReviewDate() {
        return nextReviewDate;
    }

    public String getContactName() {
        return contactName;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isFlagged() {
        return flagged;
    }

    public List<String> getFlagReasons() {
        return flagReasons;
    }

    public List<AssetSummary> getAssets() {
        return assets;
    }
}
