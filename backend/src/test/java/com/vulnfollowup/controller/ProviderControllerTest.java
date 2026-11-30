package com.vulnfollowup.controller;

import com.jayway.jsonpath.JsonPath;
import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.AssetStatus;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Environment;
import com.vulnfollowup.domain.RoleName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integración de los proveedores TIC (A12): roles, errores, regla DORA e informe.
 * Cada test crea sus datos y @Transactional los deshace al terminar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProviderControllerTest extends VulnerabilityTestSupport {

    // ---------------------------------------------------------------- ayudas

    private String proveedorJson(String name, String criticality, String nextReviewDate) {
        return "{\"name\":\"" + name + "\",\"service\":\"Servicio de prueba\",\"criticality\":\"" + criticality + "\","
                + "\"nextReviewDate\":\"" + nextReviewDate + "\",\"contactEmail\":\"contacto@example.com\"}";
    }

    private ResultActions crearProveedor(String token, String json) throws Exception {
        return mockMvc.perform(post("/api/providers")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private Asset activoProd(String name) {
        Asset asset = new Asset();
        asset.setName(name);
        asset.setType(AssetType.API);
        asset.setOwner("Equipo test");
        asset.setEnvironment(Environment.PROD);
        asset.setStatus(AssetStatus.ACTIVE);
        asset.setInternetExposed(true);
        return assetRepository.saveAndFlush(asset);
    }

    /** Vincula un activo a un proveedor como lo hace el cliente: PUT /api/assets/{id} con providerId. */
    private void vincular(String token, Asset asset, int providerId) throws Exception {
        mockMvc.perform(put("/api/assets/" + asset.getId())
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + asset.getName() + "\",\"type\":\"API\",\"owner\":\"Equipo test\","
                                + "\"environment\":\"PROD\",\"internetExposed\":true,\"providerId\":" + providerId + "}"))
                .andExpect(status().isOk());
    }

    private ResultActions informe(String token, int providerId) throws Exception {
        return mockMvc.perform(get("/api/providers/" + providerId + "/report")
                .header("Authorization", bearer(token)));
    }

    // ---------------------------------------------------------------- roles y errores

    @Test
    void analystNoPuedeCrearProveedor() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);

        crearProveedor(token, proveedorJson("zz-prov-analyst", "ALTA", "2030-01-01"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void viewerPuedeConsultarPeroNoEditar() throws Exception {
        String admin = tokenDe("test_admin", RoleName.ADMIN);
        int id = JsonPath.read(cuerpo(crearProveedor(admin, proveedorJson("zz-prov-viewer", "MEDIA", "2030-01-01"))), "$.id");
        String viewer = tokenDe("test_viewer", RoleName.VIEWER);

        mockMvc.perform(get("/api/providers").header("Authorization", bearer(viewer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("zz-prov-viewer")));
        mockMvc.perform(get("/api/providers/" + id).header("Authorization", bearer(viewer)))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/providers/" + id)
                        .header("Authorization", bearer(viewer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proveedorJson("zz-prov-viewer", "MEDIA", "2030-01-01")))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/providers")).andExpect(status().isUnauthorized());
    }

    @Test
    void nombreDuplicadoDevuelve409() throws Exception {
        String token = tokenDe("test_admin", RoleName.ADMIN);
        crearProveedor(token, proveedorJson("zz-prov-duplicado", "ALTA", "2030-01-01")).andExpect(status().isCreated());

        // Mismo nombre aunque cambien las mayúsculas
        crearProveedor(token, proveedorJson("ZZ-PROV-DUPLICADO", "BAJA", "2030-01-01"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void sinCamposObligatoriosOConEmailMalDevuelve400() throws Exception {
        String token = tokenDe("test_admin", RoleName.ADMIN);

        crearProveedor(token, "{\"name\":\"\",\"contactEmail\":\"esto-no-es-un-email\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[*].field",
                        hasItems("name", "service", "criticality", "nextReviewDate", "contactEmail")));
    }

    @Test
    void proveedorInexistenteDevuelve404() throws Exception {
        String token = tokenDe("test_viewer", RoleName.VIEWER);

        mockMvc.perform(get("/api/providers/999999").header("Authorization", bearer(token)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        informe(token, 999999).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- alta y edición

    @Test
    void altaDevuelve201ConLocationYEdicionCambiaLosDatos() throws Exception {
        String token = tokenDe("test_admin", RoleName.ADMIN);

        ResultActions creado = crearProveedor(token, proveedorJson("zz-prov-alta", "MEDIA", "2030-01-01"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/providers/")))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.flagged").value(false))
                .andExpect(jsonPath("$.assets", hasSize(0)));
        int id = JsonPath.read(cuerpo(creado), "$.id");

        mockMvc.perform(put("/api/providers/" + id)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proveedorJson("zz-prov-alta", "ALTA", "2031-01-01")))   // el mismo nombre no choca consigo mismo
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.criticality").value("ALTA"))
                .andExpect(jsonPath("$.nextReviewDate").value("2031-01-01"));
    }

    // ---------------------------------------------------------------- regla DORA

    @Test
    void revisionVencidaSaleMarcadoAunqueNoTengaVulnerabilidades() throws Exception {
        String token = tokenDe("test_admin", RoleName.ADMIN);

        ResultActions creado = crearProveedor(token, proveedorJson("zz-prov-vencido", "BAJA", "2020-01-01"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.flagged").value(true))
                .andExpect(jsonPath("$.flagReasons", contains("Revisión del contrato vencida")));
        int id = JsonPath.read(cuerpo(creado), "$.id");

        informe(token, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flagged").value(true))
                .andExpect(jsonPath("$.pending", hasSize(0)));

        // El filtro flagged=true lo encuentra
        mockMvc.perform(get("/api/providers?flagged=true").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$[*].name", hasItem("zz-prov-vencido")));
        mockMvc.perform(get("/api/providers?flagged=false").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$[*].name", org.hamcrest.Matchers.not(hasItem("zz-prov-vencido"))));
    }

    // ---------------------------------------------------------------- demo de SGE e informe

    @Test
    void demoSge_proveedorVinculadoAUnActivoConCriticaAbiertaSaleMarcadoYElInformeLaPoneLaPrimera() throws Exception {
        String admin = tokenDe("test_admin_demo", RoleName.ADMIN);   // en la demo real es admin1
        int providerId = JsonPath.read(
                cuerpo(crearProveedor(admin, proveedorJson("zz-HostingSur S.L.", "ALTA", "2030-01-01"))), "$.id");
        Asset api = activoProd("zz-API de pagos");
        vincular(admin, api, providerId);

        crear(admin, vulnerabilidad("VFU-9701", "zzp-media", valoracion("5.0", "MEDIA"), api.getId()));
        crear(admin, vulnerabilidad("VFU-9702", "zzp-critica", valoracion("9.8", "CRITICA"), api.getId()));

        informe(admin, providerId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flagged").value(true))
                .andExpect(jsonPath("$.flagReasons", contains("Criticidad ALTA con vulnerabilidades CRITICA abiertas")))
                .andExpect(jsonPath("$.pending[0].identifier").value("VFU-9702"))
                .andExpect(jsonPath("$.pending[0].severity").value("CRITICA"))
                .andExpect(jsonPath("$.provider.assets[*].name", hasItem("zz-API de pagos")))
                .andExpect(jsonPath("$.generatedAt").isNotEmpty());
    }

    @Test
    void informeOrdenadoPorPuntuacionYFechaObjetivoSinRepetidasNiResueltas() throws Exception {
        String admin = tokenDe("test_admin", RoleName.ADMIN);
        int providerId = JsonPath.read(
                cuerpo(crearProveedor(admin, proveedorJson("zz-prov-informe", "MEDIA", "2030-01-01"))), "$.id");
        Asset a1 = activoProd("zz-informe-a1");
        Asset a2 = activoProd("zz-informe-a2");
        vincular(admin, a1, providerId);
        vincular(admin, a2, providerId);

        // 5.0 con fecha lejana (2031)
        ResultActions v1 = crear(admin, vulnerabilidad("VFU-9711", "zzi-1", valoracion("5.0", "MEDIA"), a1.getId()));
        asignar(admin, idDe(v1), null, "2031-01-01", versionDe(v1)).andExpect(status().isOk());
        // 9.8 en LOS DOS activos del proveedor: tiene que salir una sola vez
        crear(admin, vulnerabilidad("VFU-9712", "zzi-2", valoracion("9.8", "CRITICA"), a1.getId(), a2.getId()));
        // 5.0 con fecha ya vencida: va antes que la anterior (misma puntuación, fecha más próxima)
        ResultActions v3 = crear(admin, vulnerabilidad("VFU-9713", "zzi-3", valoracion("5.0", "MEDIA"), a2.getId()));
        asignar(admin, idDe(v3), null, "2020-01-01", versionDe(v3)).andExpect(status().isOk());
        // 8.0 resuelta: no aparece
        ResultActions v4 = crear(admin, vulnerabilidad("VFU-9714", "zzi-4", valoracion("8.0", "ALTA"), a1.getId()));
        cambiarEstado(admin, idDe(v4), "PENDIENTE_REMEDIACION", "En marcha", null, versionDe(v4))
                .andExpect(status().isOk());
        cambiarEstado(admin, idDe(v4), "RESUELTA", "Arreglada", null, 1).andExpect(status().isOk());

        informe(admin, providerId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pending[*].identifier", contains("VFU-9712", "VFU-9713", "VFU-9711")))
                .andExpect(jsonPath("$.pending[1].overdue").value(true))
                .andExpect(jsonPath("$.pending[2].overdue").value(false))
                .andExpect(jsonPath("$.pending[0].overdue").value(false));   // sin fecha objetivo
    }
}
