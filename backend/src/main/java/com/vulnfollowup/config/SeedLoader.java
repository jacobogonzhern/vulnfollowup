package com.vulnfollowup.config;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Criticality;
import com.vulnfollowup.domain.Environment;
import com.vulnfollowup.domain.IctProvider;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.IctProviderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

// Guarda los proveedores y activos de prueba
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class SeedLoader {

    private final IctProviderRepository providerRepository;
    private final AssetRepository assetRepository;
    private final JsonMapper jsonMapper;
    private final Resource providersFile;
    private final Resource assetsFile;

    public SeedLoader(IctProviderRepository providerRepository, AssetRepository assetRepository,
                      JsonMapper jsonMapper,
                      @Value("${app.seed.providers-file}") Resource providersFile,
                      @Value("${app.seed.assets-file}") Resource assetsFile) {
        this.providerRepository = providerRepository;
        this.assetRepository = assetRepository;
        this.jsonMapper = jsonMapper;
        this.providersFile = providersFile;
        this.assetsFile = assetsFile;
    }

    @Transactional(rollbackFor = IOException.class)
    public void loadProvidersAndAssets() throws IOException {
        Map<String, IctProvider> byName = new HashMap<>();
        try (InputStream in = providersFile.getInputStream()) {
            for (ProviderSeed seed : jsonMapper.readValue(in, ProviderSeed[].class)) {
                IctProvider provider = new IctProvider();
                provider.setName(seed.getName());
                provider.setService(seed.getService());
                provider.setCriticality(seed.getCriticality());
                provider.setContractRef(seed.getContractRef());
                provider.setContractEnd(seed.getContractEnd());
                provider.setNextReviewDate(seed.getNextReviewDate());
                provider.setContactName(seed.getContactName());
                provider.setContactEmail(seed.getContactEmail());
                byName.put(seed.getName(), providerRepository.save(provider));
            }
        }

        try (InputStream in = assetsFile.getInputStream()) {
            for (AssetSeed seed : jsonMapper.readValue(in, AssetSeed[].class)) {
                Asset asset = new Asset();
                asset.setName(seed.getName());
                asset.setType(seed.getType());
                asset.setOwner(seed.getOwner());
                asset.setEnvironment(seed.getEnvironment());
                asset.setInternetExposed(seed.isInternetExposed());
                if (seed.getProviderName() != null) {
                    IctProvider provider = byName.get(seed.getProviderName());
                    if (provider == null) {
                        throw new IllegalStateException("El activo " + seed.getName() + " usa un proveedor que no está en "
                                + providersFile.getFilename() + ": " + seed.getProviderName());
                    }
                    asset.setProvider(provider);
                }
                assetRepository.save(asset);
            }
        }
    }

    static class ProviderSeed {

        private String name;
        private String service;
        private Criticality criticality;
        private String contractRef;
        private LocalDate contractEnd;
        private LocalDate nextReviewDate;
        private String contactName;
        private String contactEmail;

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
    }

    static class AssetSeed {

        private String name;
        private AssetType type;
        private String owner;
        private Environment environment;
        private boolean internetExposed;
        private String providerName;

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

        public boolean isInternetExposed() {
            return internetExposed;
        }

        public void setInternetExposed(boolean internetExposed) {
            this.internetExposed = internetExposed;
        }

        public String getProviderName() {
            return providerName;
        }

        public void setProviderName(String providerName) {
            this.providerName = providerName;
        }
    }
}
