package com.vulnfollowup.repository;

import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Environment;
import com.vulnfollowup.domain.Role;
import com.vulnfollowup.domain.RoleName;
import com.vulnfollowup.domain.Vulnerability;
import com.vulnfollowup.domain.VulnerabilityReference;
import com.vulnfollowup.domain.VulnerabilityStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prueba de la A04: guarda y lee un activo y una vulnerabilidad con sus activos.
 * Usa la base de datos PostgreSQL real (hay que tener Docker Compose arrancado).
 * @Transactional hace que al acabar cada test se deshagan los cambios: no deja datos.
 */
@SpringBootTest
@Transactional
class PersistenciaTest {

    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private AppUserRepository appUserRepository;
    @Autowired
    private AssetRepository assetRepository;
    @Autowired
    private VulnerabilityRepository vulnerabilityRepository;
    @Autowired
    private EntityManager entityManager;

    // Crea un usuario, porque vulnerability.created_by es obligatorio
    private AppUser crearUsuario() {
        Role admin = roleRepository.findByName(RoleName.ADMIN).orElseThrow();

        AppUser user = new AppUser();
        user.setUsername("usuario_test");
        user.setPasswordHash("hash_de_prueba");
        user.setFullName("Usuario de Prueba");
        user.setEmail("usuario_test@example.com");
        user.setRole(admin);
        return appUserRepository.save(user);
    }

    @Test
    void guardaYLeeUnActivo() {
        Asset asset = new Asset();
        asset.setName("Servidor de prueba");
        asset.setType(AssetType.SERVIDOR);
        asset.setOwner("Equipo de sistemas");
        asset.setEnvironment(Environment.DEV);
        Asset guardado = assetRepository.save(asset);

        // flush envía el INSERT a la base de datos; clear vacía la caché de JPA,
        // así el findById siguiente lee de verdad de la base de datos
        entityManager.flush();
        entityManager.clear();

        Asset leido = assetRepository.findById(guardado.getId()).orElseThrow();
        assertEquals("Servidor de prueba", leido.getName());
        assertEquals(Environment.DEV, leido.getEnvironment());
        assertNotNull(leido.getCreatedAt());
    }

    @Test
    void guardaYLeeUnaVulnerabilidadConSusActivos() {
        AppUser user = crearUsuario();

        Asset asset = new Asset();
        asset.setName("API de prueba");
        asset.setType(AssetType.API);
        asset.setOwner("Equipo de desarrollo");
        asset.setEnvironment(Environment.PROD);
        assetRepository.save(asset);

        Vulnerability vuln = new Vulnerability();
        vuln.setIdentifier("CVE-0000-0001");
        vuln.setTitle("Vulnerabilidad de prueba");
        vuln.setCreatedBy(user);
        vuln.getAssets().add(asset);
        vuln.addReference(new VulnerabilityReference("https://example.com/aviso"));
        vulnerabilityRepository.save(vuln);

        entityManager.flush();
        entityManager.clear();

        Vulnerability leida = vulnerabilityRepository.findByIdentifier("CVE-0000-0001").orElseThrow();
        assertEquals(VulnerabilityStatus.ABIERTA, leida.getStatus());
        assertNotNull(leida.getVersion());
        assertEquals(1, leida.getAssets().size());
        assertEquals("API de prueba", leida.getAssets().iterator().next().getName());
        assertEquals(1, leida.getReferences().size());
    }

    @Test
    void encuentraUsuarioPorUsername() {
        crearUsuario();
        entityManager.flush();
        entityManager.clear();

        assertTrue(appUserRepository.findByUsername("usuario_test").isPresent());
    }
}
