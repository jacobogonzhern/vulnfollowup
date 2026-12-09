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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas del dashboard y de la prioridad operativa (A12).
 * En la base de datos puede haber datos de la carga inicial, así que los tests comparan el resumen
 * de ANTES con el de DESPUÉS de crear sus datos (la diferencia es lo que han añadido ellos).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardControllerTest extends VulnerabilityTestSupport {

    private Map<String, Object> resumen(String token) throws Exception {
        String body = cuerpo(mockMvc.perform(get("/api/dashboard/summary").header("Authorization", bearer(token)))
                .andExpect(status().isOk()));
        return JsonPath.read(body, "$");
    }

    private long numero(Map<String, Object> resumen, String campo) {
        return ((Number) resumen.get(campo)).longValue();
    }

    @SuppressWarnings("unchecked")
    private long numero(Map<String, Object> resumen, String mapa, String clave) {
        return ((Number) ((Map<String, Object>) resumen.get(mapa)).get(clave)).longValue();
    }

    private Asset activo(String name, Environment environment, boolean expuesto) {
        Asset asset = new Asset();
        asset.setName(name);
        asset.setType(AssetType.API);
        asset.setOwner("Equipo test");
        asset.setEnvironment(environment);
        asset.setStatus(AssetStatus.ACTIVE);
        asset.setInternetExposed(expuesto);
        return assetRepository.saveAndFlush(asset);
    }

    @Test
    void cualquierRolPuedeConsultarYSinTokenDevuelve401() throws Exception {
        for (RoleName role : RoleName.values()) {
            String token = tokenDe("test_" + role.name().toLowerCase(), role);
            mockMvc.perform(get("/api/dashboard/summary").header("Authorization", bearer(token)))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/dashboard/summary")).andExpect(status().isUnauthorized());
    }

    @Test
    void losRecuentosSonCorrectosYLaSumaDeEstadosCoincideConElTotal() throws Exception {
        String token = tokenDe("test_admin", RoleName.ADMIN);
        Asset activo = activo("zz-dash-activo", Environment.DEV, false);
        Map<String, Object> antes = resumen(token);

        crear(token, vulnerabilidad("VFU-9801", "zzd-1", valoracion("9.8", "CRITICA"), activo.getId()));
        crear(token, vulnerabilidad("VFU-9802", "zzd-2", valoracion("9.0", "CRITICA"), activo.getId()));
        ResultActions tercera = crear(token, vulnerabilidad("VFU-9803", "zzd-3", valoracion("5.0", "MEDIA"), activo.getId()));
        cambiarEstado(token, idDe(tercera), "PENDIENTE_REMEDIACION", "En marcha", null, versionDe(tercera))
                .andExpect(status().isOk());
        // Una pendiente con la fecha objetivo vencida
        ResultActions cuarta = crear(token, vulnerabilidad("VFU-9804", "zzd-4", valoracion("2.0", "BAJA"), activo.getId()));
        asignar(token, idDe(cuarta), null, "2020-01-01", versionDe(cuarta)).andExpect(status().isOk());

        Map<String, Object> despues = resumen(token);

        assertEquals(4, numero(despues, "total") - numero(antes, "total"));
        assertEquals(2, numero(despues, "bySeverity", "CRITICA") - numero(antes, "bySeverity", "CRITICA"));
        assertEquals(1, numero(despues, "bySeverity", "MEDIA") - numero(antes, "bySeverity", "MEDIA"));
        assertEquals(1, numero(despues, "bySeverity", "BAJA") - numero(antes, "bySeverity", "BAJA"));
        assertEquals(3, numero(despues, "byStatus", "ABIERTA") - numero(antes, "byStatus", "ABIERTA"));
        assertEquals(1, numero(despues, "byStatus", "PENDIENTE_REMEDIACION")
                - numero(antes, "byStatus", "PENDIENTE_REMEDIACION"));
        assertEquals(1, numero(despues, "overdue") - numero(antes, "overdue"));

        // La suma de los estados es siempre el total
        long suma = 0;
        for (String estado : new String[] {"ABIERTA", "PENDIENTE_REMEDIACION", "RESUELTA", "CERRADA"}) {
            suma += numero(despues, "byStatus", estado);
        }
        assertEquals(numero(despues, "total"), suma);
    }

    @Test
    void losProveedoresMarcadosSeCuentan() throws Exception {
        String token = tokenDe("test_admin", RoleName.ADMIN);
        long antes = numero(resumen(token), "flaggedProviders");

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/providers")
                .header("Authorization", bearer(token))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content("{\"name\":\"zz-dash-prov\",\"service\":\"Test\",\"criticality\":\"BAJA\","
                        + "\"nextReviewDate\":\"2020-01-01\"}")).andExpect(status().isCreated());

        assertEquals(antes + 1, numero(resumen(token), "flaggedProviders"));
    }

    // ---------------------------------------------------------------- prioridad operativa

    @Test
    void unaMediaEnProdExpuestoTieneMasPrioridadQueLaMismaEnDev() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        Asset prod = activo("zz-prio-prod", Environment.PROD, true);
        Asset dev = activo("zz-prio-dev", Environment.DEV, false);

        int enProd = idDe(crear(token, vulnerabilidad("VFU-9811", "zzprio-prod", valoracion("5.0", "MEDIA"), prod.getId())));
        int enDev = idDe(crear(token, vulnerabilidad("VFU-9812", "zzprio-dev", valoracion("5.0", "MEDIA"), dev.getId())));

        mockMvc.perform(get("/api/vulnerabilities/" + enProd).header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.priority").value("ALTA"));
        mockMvc.perform(get("/api/vulnerabilities/" + enDev).header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.priority").value("MEDIA"));
        // También en el listado
        mockMvc.perform(get("/api/vulnerabilities?search=zzprio&sort=identifier,asc")
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.content[0].priority").value("ALTA"))
                .andExpect(jsonPath("$.content[1].priority").value("MEDIA"));
    }
}
