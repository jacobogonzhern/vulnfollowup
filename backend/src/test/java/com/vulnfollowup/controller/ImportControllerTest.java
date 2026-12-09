package com.vulnfollowup.controller;

import com.jayway.jsonpath.JsonPath;
import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.RoleName;
import com.vulnfollowup.repository.AppUserRepository;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.AuditLogRepository;
import com.vulnfollowup.repository.ImportJobRepository;
import com.vulnfollowup.repository.RoleRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integración de la importación (A10): fichero correcto, fichero erróneo con rollback, JSON mal
 * formado, identificador duplicado y permisos.
 *
 * A diferencia de los otros tests, este NO usa @Transactional: hay que comprobar que la transacción de la
 * importación hace commit o rollback de verdad y que el import_job sobrevive al rollback. Por eso cada test
 * borra al terminar todo lo que creó (todo lleva el prefijo IMPTEST). Necesita la base de datos arrancada.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ImportControllerTest {

    private static final String PASSWORD = "clave-de-prueba-123";
    private static final String PREFIX = "IMPTEST";
    private static final String VECTOR = "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private AppUserRepository appUserRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AssetRepository assetRepository;
    @Autowired private ImportJobRepository importJobRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @MockitoSpyBean private VulnerabilityRepository vulnerabilityRepository;

    private String adminToken;

    @BeforeEach
    void preparar() throws Exception {
        limpiar();
        crearUsuario(PREFIX + "_admin", RoleName.ADMIN);
        crearUsuario(PREFIX + "_analyst", RoleName.ANALYST);
        crearUsuario(PREFIX + "_viewer", RoleName.VIEWER);
        adminToken = login(PREFIX + "_admin");
        jdbc.update("INSERT INTO asset (name, type, owner, environment) VALUES (?, 'API', 'Equipo test', 'DEV')",
                PREFIX + " activo");
    }

    @AfterEach
    void limpiar() {
        Mockito.reset(vulnerabilityRepository);
        // Orden por las claves ajenas. vulnerability_*, cvss_assessment y remediation_comment caen por ON DELETE CASCADE.
        jdbc.update("DELETE FROM vulnerability WHERE identifier LIKE ?", PREFIX + "%");
        jdbc.update("DELETE FROM audit_log WHERE user_id IN (SELECT id FROM app_user WHERE username LIKE ?)", PREFIX + "%");
        jdbc.update("DELETE FROM import_job WHERE started_by IN (SELECT id FROM app_user WHERE username LIKE ?)", PREFIX + "%");
        jdbc.update("DELETE FROM asset WHERE name LIKE ?", PREFIX + "%");
        jdbc.update("DELETE FROM app_user WHERE username LIKE ?", PREFIX + "%");
    }

    // ---------------------------------------------------------------- fichero correcto

    @Test
    void ficheroCorrectoImporta20VulnerabilidadesYQuedaCompletada() throws Exception {
        long antes = contar();
        ResultActions result = importarYEsperar(adminToken, "ok.json", ficheroCon(20, null));

        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETADA"))
                .andExpect(jsonPath("$.totalRecords").value(20))
                .andExpect(jsonPath("$.importedRecords").value(20))
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.startedBy.username").value(PREFIX + "_admin"))
                .andExpect(jsonPath("$.finishedAt").exists());

        assertEquals(antes + 20, contar());
        // cada una con su valoración vigente, su activo y el estado del fichero
        assertEquals(20, jdbc.queryForObject("SELECT count(*) FROM cvss_assessment c JOIN vulnerability v ON v.id = c.vulnerability_id "
                + "WHERE v.identifier LIKE ? AND c.is_current", Integer.class, PREFIX + "%"));
        assertEquals(20, jdbc.queryForObject("SELECT count(*) FROM vulnerability_asset va JOIN vulnerability v ON v.id = va.vulnerability_id "
                + "WHERE v.identifier LIKE ?", Integer.class, PREFIX + "%"));
        assertEquals("RESUELTA", jdbc.queryForObject("SELECT status FROM vulnerability WHERE identifier = ?",
                String.class, PREFIX + "-0002"));
        // una fila en audit_log con la importación
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM audit_log a JOIN app_user u ON u.id = a.user_id "
                + "WHERE a.action = 'IMPORT' AND u.username = ?", Integer.class, PREFIX + "_admin"));

        // y el estado se puede consultar con GET
        int id = JsonPath.read(cuerpo(result), "$.id");
        mockMvc.perform(get("/api/imports/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETADA"))
                .andExpect(jsonPath("$.importedRecords").value(20));
    }

    // ---------------------------------------------------------------- fichero erróneo y rollback

    @Test
    void ficheroConErroresQuedaFallidaConLosErroresYNoGuardaNada() throws Exception {
        long antes = contar();
        // 20 registros; el 7 con un activo que no existe y el 12 con una severidad que no corresponde a la puntuación
        String json = ficheroCon(20, (i, r) -> {
            if (i == 7) r.put("assetNames", "[\"Activo inexistente\"]");
            if (i == 12) r.put("severity", "\"BAJA\"");
        });
        ResultActions result = importarYEsperar(adminToken, "malo.json", json);

        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FALLIDA"))
                .andExpect(jsonPath("$.totalRecords").value(20))
                .andExpect(jsonPath("$.importedRecords").value(0))
                .andExpect(jsonPath("$.errors", hasSize(2)))
                .andExpect(jsonPath("$.errors", hasItem(startsWith("Registro 7: assetNames: no existe el activo 'Activo inexistente'"))))
                .andExpect(jsonPath("$.errors", hasItem(startsWith("Registro 12: severity:"))));

        assertEquals(antes, contar(), "no debe quedar ninguna vulnerabilidad: 0 filas nuevas");
        // el job y la auditoría SÍ se guardan: están fuera de la transacción de la importación
        int id = JsonPath.read(cuerpo(result), "$.id");
        assertTrue(importJobRepository.findById((long) id).isPresent());
        mockMvc.perform(get("/api/imports/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FALLIDA"))
                .andExpect(jsonPath("$.errors", hasSize(2)));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM audit_log a JOIN app_user u ON u.id = a.user_id "
                + "WHERE a.action = 'IMPORT' AND a.details LIKE '%FALLIDA%' AND u.username = ?", Integer.class,
                PREFIX + "_admin"));
    }

    @Test
    void siFallaAlGuardarElRegistro15SeDeshacenLosCatorcePrimeros() throws Exception {
        long antes = contar();
        // El fichero es válido, así que pasa la validación. Se fuerza un fallo de la base de datos en el registro 15:
        // los 14 anteriores ya están insertados dentro de la transacción y el rollback tiene que quitarlos.
        Mockito.doThrow(new DataIntegrityViolationException("fallo simulado de la base de datos"))
                .when(vulnerabilityRepository)
                .saveAndFlush(ArgumentMatchers.argThat(v -> v != null && (PREFIX + "-0015").equals(v.getIdentifier())));

        ResultActions result = importarYEsperar(adminToken, "ok.json", ficheroCon(20, null));

        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FALLIDA"))
                .andExpect(jsonPath("$.importedRecords").value(0))
                .andExpect(jsonPath("$.errors[0]", containsString("se ha deshecho la importación")));
        assertEquals(antes, contar(), "el rollback debe haber quitado también los 14 primeros");
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM cvss_assessment c JOIN vulnerability v ON v.id = c.vulnerability_id "
                + "WHERE v.identifier LIKE ?", Integer.class, PREFIX + "%"));
        // el job sigue ahí con su estado, a pesar del rollback
        int id = JsonPath.read(cuerpo(result), "$.id");
        assertTrue(importJobRepository.findById((long) id).isPresent());
    }

    // ---------------------------------------------------------------- JSON mal formado y duplicados

    @Test
    void jsonMalFormadoQuedaFallidoSinGuardarNada() throws Exception {
        long antes = contar();
        importarYEsperar(adminToken, "roto.json", "[ { \"identifier\": \"" + PREFIX + "-1\", ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FALLIDA"))
                .andExpect(jsonPath("$.importedRecords").value(0))
                .andExpect(jsonPath("$.errors[0]", startsWith("El fichero no es un JSON válido")));
        // un JSON válido pero que no es una lista
        importarYEsperar(adminToken, "objeto.json", "{\"identifier\":\"x\"}")
                .andExpect(jsonPath("$.status").value("FALLIDA"));
        assertEquals(antes, contar());
    }

    @Test
    void identificadorDuplicadoEnElFicheroOEnLaBaseDeDatosEsError() throws Exception {
        long antes = contar();
        // repetido dentro del fichero: el registro 3 repite el 1
        importarYEsperar(adminToken, "dup.json", ficheroCon(5, (i, r) -> {
            if (i == 3) r.put("identifier", "\"" + PREFIX + "-0001\"");
        })).andExpect(jsonPath("$.status").value("FALLIDA"))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0]", startsWith("Registro 3: identifier: " + PREFIX + "-0001 está repetido en el fichero")));
        assertEquals(antes, contar());

        // ya existente en la base de datos: se importa bien una vez y la segunda falla entera
        importarYEsperar(adminToken, "ok.json", ficheroCon(3, null)).andExpect(jsonPath("$.status").value("COMPLETADA"));
        importarYEsperar(adminToken, "ok.json", ficheroCon(3, null))
                .andExpect(jsonPath("$.status").value("FALLIDA"))
                .andExpect(jsonPath("$.errors", hasSize(3)))
                .andExpect(jsonPath("$.errors[0]", startsWith("Registro 1: identifier: " + PREFIX + "-0001 ya existe en la base de datos")));
        assertEquals(antes + 3, contar());
    }

    // ---------------------------------------------------------------- permisos y peticiones incorrectas

    @Test
    void soloElAdminPuedeImportar() throws Exception {
        long antes = contar();
        for (String user : List.of(PREFIX + "_analyst", PREFIX + "_viewer")) {
            importarSinEsperar(login(user), "ok.json", ficheroCon(3, null))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));
            mockMvc.perform(get("/api/imports/1").header("Authorization", "Bearer " + login(user)))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(multipart("/api/imports").file(new MockMultipartFile("file", "ok.json", "application/json",
                        ficheroCon(3, null).getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isUnauthorized());
        assertEquals(antes, contar());
    }

    @Test
    void importacionInexistenteEs404YSinFicheroEs400() throws Exception {
        mockMvc.perform(get("/api/imports/999999999").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(multipart("/api/imports").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
        importarSinEsperar(adminToken, "vacio.json", "").andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------- segundo plano y contadores compartidos (A13, A14)

    @Test
    void variasImportacionesALaVezTerminanYLosContadoresCuadran() throws Exception {
        int completadasAntes = JsonPath.read(cuerpo(mockMvc.perform(get("/api/imports/stats")
                .header("Authorization", "Bearer " + adminToken))), "$.completed");
        // tres ficheros válidos con identificadores distintos, lanzados sin esperar entre ellos
        List<Integer> ids = new ArrayList<>();
        for (int lote = 0; lote < 3; lote++) {
            final int base = lote * 100;
            String json = ficheroCon(5, (i, r) -> r.put("identifier",
                    "\"" + PREFIX + "-" + String.format("%04d", base + i) + "\""));
            ids.add(JsonPath.read(cuerpo(importarSinEsperar(adminToken, "lote" + lote + ".json", json)
                    .andExpect(status().isAccepted())), "$.id"));
        }
        long limite = System.currentTimeMillis() + 30_000;
        for (int id : ids) {
            while (true) {
                String estado = JsonPath.read(cuerpo(mockMvc.perform(get("/api/imports/" + id)
                        .header("Authorization", "Bearer " + adminToken))), "$.status");
                if (estado.equals("COMPLETADA")) {
                    break;
                }
                assertTrue(!estado.equals("FALLIDA") && System.currentTimeMillis() < limite,
                        "importación " + id + ": " + estado);
                Thread.sleep(50);
            }
        }
        assertEquals(15, jdbc.queryForObject("SELECT count(*) FROM vulnerability WHERE identifier LIKE ?",
                Integer.class, PREFIX + "%"));
        mockMvc.perform(get("/api/imports/stats").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(completadasAntes + 3))
                .andExpect(jsonPath("$.inProgress").value(0));
    }

    // ---------------------------------------------------------------- ayudas

    @FunctionalInterface
    interface Editor { void edit(int number, java.util.Map<String, String> fields); }

    /** JSON con n registros válidos (PREFIX-0001…), todos sobre el activo de prueba. El editor cambia campos de uno. */
    private String ficheroCon(int n, Editor editor) {
        List<String> records = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            java.util.Map<String, String> f = new java.util.LinkedHashMap<>();
            f.put("identifier", "\"" + PREFIX + "-" + String.format("%04d", i) + "\"");
            f.put("title", "\"Vulnerabilidad de prueba " + i + "\"");
            f.put("description", "\"Descripción\"");
            f.put("publishedDate", "\"2026-10-01\"");
            f.put("assetNames", "[\"" + PREFIX + " activo\"]");
            f.put("cvssVersion", "\"3.1\"");
            f.put("vector", "\"" + VECTOR + "\"");
            f.put("baseScore", "9.8");
            f.put("severity", "\"CRITICA\"");
            f.put("status", i == 2 ? "\"RESUELTA\"" : "\"ABIERTA\"");
            f.put("references", "[\"https://example.com/" + i + "\"]");
            if (editor != null) editor.edit(i, f);
            records.add("{" + String.join(",", f.entrySet().stream().map(e -> "\"" + e.getKey() + "\":" + e.getValue()).toList()) + "}");
        }
        return "[" + String.join(",", records) + "]";
    }

    private ResultActions importarSinEsperar(String token, String nombre, String contenido) throws Exception {
        return mockMvc.perform(multipart("/api/imports")
                .file(new MockMultipartFile("file", nombre, "application/json", contenido.getBytes(StandardCharsets.UTF_8)))
                .header("Authorization", "Bearer " + token));
    }

    /**
     * La importación es en segundo plano (A13): el POST responde 202 con Location y el job sin terminar; se consulta
     * GET /api/imports/{id} hasta que esté COMPLETADA o FALLIDA y se devuelve esa última respuesta.
     */
    private ResultActions importarYEsperar(String token, String nombre, String contenido) throws Exception {
        ResultActions post = importarSinEsperar(token, nombre, contenido)
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", containsString("/api/imports/")))
                .andExpect(jsonPath("$.status").value(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is("PENDIENTE"), org.hamcrest.Matchers.is("EN_CURSO"),
                        org.hamcrest.Matchers.is("COMPLETADA"), org.hamcrest.Matchers.is("FALLIDA"))));
        int id = JsonPath.read(cuerpo(post), "$.id");
        long limite = System.currentTimeMillis() + 20_000;
        while (true) {
            ResultActions get = mockMvc.perform(get("/api/imports/" + id).header("Authorization", "Bearer " + adminToken));
            String estado = JsonPath.read(cuerpo(get), "$.status");
            if (estado.equals("COMPLETADA") || estado.equals("FALLIDA")) {
                return get;
            }
            if (System.currentTimeMillis() > limite) {
                throw new AssertionError("La importación " + id + " no terminó en 20 s (estado " + estado + ")");
            }
            Thread.sleep(50);
        }
    }

    private String cuerpo(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private long contar() {
        return jdbc.queryForObject("SELECT count(*) FROM vulnerability", Long.class);
    }

    private void crearUsuario(String username, RoleName role) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setFullName("Usuario de prueba " + username);
        user.setEmail(username + "@example.com");
        user.setRole(roleRepository.findByName(role).orElseThrow());
        user.setActive(true);
        appUserRepository.save(user);
    }

    private String login(String username) throws Exception {
        String body = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
