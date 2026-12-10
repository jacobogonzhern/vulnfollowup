package com.vulnfollowup.config;

import com.vulnfollowup.dto.ImportJobResponse;
import com.vulnfollowup.repository.AppUserRepository;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;
import com.vulnfollowup.service.ImportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

// Carga los datos de prueba al arrancar si APP_SEED=true
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class SeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedRunner.class);

    private final AssetRepository assetRepository;
    private final VulnerabilityRepository vulnerabilityRepository;
    private final AppUserRepository appUserRepository;
    private final ImportService importService;
    private final SeedLoader seedLoader;

    private final String adminUsername;
    private final Resource vulnerabilitiesFile;

    public SeedRunner(AssetRepository assetRepository, VulnerabilityRepository vulnerabilityRepository,
                      AppUserRepository appUserRepository, ImportService importService, SeedLoader seedLoader,
                      @Value("${app.seed.admin-username}") String adminUsername,
                      @Value("${app.seed.vulnerabilities-file}") Resource vulnerabilitiesFile) {
        this.assetRepository = assetRepository;
        this.vulnerabilityRepository = vulnerabilityRepository;
        this.appUserRepository = appUserRepository;
        this.importService = importService;
        this.seedLoader = seedLoader;
        this.adminUsername = adminUsername;
        this.vulnerabilitiesFile = vulnerabilitiesFile;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        if (vulnerabilityRepository.count() > 0) {
            log.info("Carga inicial omitida: la base de datos ya tiene vulnerabilidades");
            return;
        }
        if (appUserRepository.findByUsername(adminUsername).isEmpty()) {
            log.warn("Carga inicial omitida: no existe el usuario {}", adminUsername);
            return;
        }

        if (assetRepository.count() == 0) {
            seedLoader.loadProvidersAndAssets();
            log.info("Carga inicial: proveedores y activos cargados");
        }

        byte[] content;
        try (InputStream in = vulnerabilitiesFile.getInputStream()) {
            content = in.readAllBytes();
        }
        ImportJobResponse job = importService.start(vulnerabilitiesFile.getFilename(), content, adminUsername);
        if (job.getErrors().isEmpty()) {
            log.info("Carga inicial: {} vulnerabilidades importadas (import_job {})", job.getImportedRecords(), job.getId());
        } else {
            log.error("Carga inicial FALLIDA (import_job {}): {}", job.getId(), job.getErrors());
        }
    }
}
