package com.vulnfollowup.config;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Criticality;
import com.vulnfollowup.domain.Environment;
import com.vulnfollowup.domain.IctProvider;
import com.vulnfollowup.dto.ImportJobResponse;
import com.vulnfollowup.repository.AppUserRepository;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.IctProviderRepository;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Carga inicial (CU1): proveedores y activos de prueba y las vulnerabilidades del fichero JSON.
 *
 * Solo se ejecuta si app.seed.enabled=true (variable de entorno APP_SEED=true) y solo si la base de datos no
 * tiene vulnerabilidades, así que arrancar dos veces con APP_SEED=true no duplica nada. Las rutas de los
 * ficheros están en application.yml (app.seed.*), no en el código.
 * Las vulnerabilidades se cargan con el mismo ImportService que usa POST /api/imports: misma validación,
 * misma transacción única y su import_job y su auditoría.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class SeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedRunner.class);

    record ProviderSeed(String name, String service, Criticality criticality, String contractRef,
                        LocalDate contractEnd, LocalDate nextReviewDate, String contactName, String contactEmail) { }

    record AssetSeed(String name, AssetType type, String owner, Environment environment, boolean internetExposed,
                     String providerName) { }

    private final IctProviderRepository providerRepository;
    private final AssetRepository assetRepository;
    private final VulnerabilityRepository vulnerabilityRepository;
    private final AppUserRepository appUserRepository;
    private final ImportService importService;
    private final JsonMapper jsonMapper;
    private final TransactionTemplate transactionTemplate;

    private final String adminUsername;
    private final Resource providersFile;
    private final Resource assetsFile;
    private final Resource vulnerabilitiesFile;

    public SeedRunner(IctProviderRepository providerRepository, AssetRepository assetRepository,
                      VulnerabilityRepository vulnerabilityRepository, AppUserRepository appUserRepository,
                      ImportService importService, JsonMapper jsonMapper, PlatformTransactionManager txManager,
                      @Value("${app.seed.admin-username}") String adminUsername,
                      @Value("${app.seed.providers-file}") Resource providersFile,
                      @Value("${app.seed.assets-file}") Resource assetsFile,
                      @Value("${app.seed.vulnerabilities-file}") Resource vulnerabilitiesFile) {
        this.providerRepository = providerRepository;
        this.assetRepository = assetRepository;
        this.vulnerabilityRepository = vulnerabilityRepository;
        this.appUserRepository = appUserRepository;
        this.importService = importService;
        this.jsonMapper = jsonMapper;
        this.transactionTemplate = new TransactionTemplate(txManager);
        this.adminUsername = adminUsername;
        this.providersFile = providersFile;
        this.assetsFile = assetsFile;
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
            // Proveedores y activos en una sola transacción: o entran todos o ninguno
            transactionTemplate.executeWithoutResult(status -> seedProvidersAndAssets());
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

    private void seedProvidersAndAssets() {
        List<ProviderSeed> providers = read(providersFile, new TypeReference<List<ProviderSeed>>() { });
        Map<String, IctProvider> byName = new HashMap<>();
        for (ProviderSeed seed : providers) {
            IctProvider provider = new IctProvider();
            provider.setName(seed.name());
            provider.setService(seed.service());
            provider.setCriticality(seed.criticality());
            provider.setContractRef(seed.contractRef());
            provider.setContractEnd(seed.contractEnd());
            provider.setNextReviewDate(seed.nextReviewDate());
            provider.setContactName(seed.contactName());
            provider.setContactEmail(seed.contactEmail());
            byName.put(seed.name(), providerRepository.save(provider));
        }
        for (AssetSeed seed : read(assetsFile, new TypeReference<List<AssetSeed>>() { })) {
            Asset asset = new Asset();
            asset.setName(seed.name());
            asset.setType(seed.type());
            asset.setOwner(seed.owner());
            asset.setEnvironment(seed.environment());
            asset.setInternetExposed(seed.internetExposed());
            if (seed.providerName() != null) {
                IctProvider provider = byName.get(seed.providerName());
                if (provider == null) {
                    throw new IllegalStateException("El activo " + seed.name() + " usa un proveedor que no está en "
                            + providersFile.getFilename() + ": " + seed.providerName());
                }
                asset.setProvider(provider);
            }
            assetRepository.save(asset);
        }
    }

    private <T> T read(Resource resource, TypeReference<T> type) {
        try (InputStream in = resource.getInputStream()) {
            return jsonMapper.readValue(in, type);
        } catch (IOException e) {
            throw new IllegalStateException("No se puede leer el fichero de carga inicial " + resource, e);
        }
    }
}
