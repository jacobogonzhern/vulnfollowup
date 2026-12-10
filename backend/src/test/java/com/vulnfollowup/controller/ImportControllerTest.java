package com.vulnfollowup.controller;

import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import com.jayway.jsonpath.JsonPath;
import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.RoleName;
import com.vulnfollowup.repository.AppUserRepository;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.RoleRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;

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

@SpringBootTest
@AutoConfigureMockMvc
class ImportControllerTest {

    private static final String PASSWORD = "clave-de-prueba-123";
    private static final String PREFIX = "IMPTEST";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private AppUserRepository appUserRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeEach
    void preparar() throws Exception {
        limpiar();
        crearUsuario(PREFIX + "_admin", RoleName.ADMIN);
        crearUsuario(PREFIX + "_viewer", RoleName.VIEWER);
        adminToken = login(PREFIX + "_admin");
        jdbc.update("INSERT INTO asset (name, type, owner, environment) VALUES (?, 'API', 'Equipo test', 'DEV')",
                PREFIX + " activo");
    }

    @AfterEach
    void limpiar() {
        jdbc.update("DELETE FROM vulnerability WHERE identifier LIKE ?", PREFIX + "%");
        jdbc.update("DELETE FROM audit_log WHERE user_id IN (SELECT id FROM app_user WHERE username LIKE ?)", PREFIX + "%");
        jdbc.update("DELETE FROM import_job WHERE started_by IN (SELECT id FROM app_user WHERE username LIKE ?)", PREFIX + "%");
        jdbc.update("DELETE FROM asset WHERE name LIKE ?", PREFIX + "%");
        jdbc.update("DELETE FROM app_user WHERE username LIKE ?", PREFIX + "%");
    }

    @Test
    void ficheroCorrectoSeImporta() throws Exception {
        String fichero = "[" + registro(1, PREFIX + " activo", "https://example.com") + ","
                + registro(2, PREFIX + " activo", "https://example.com") + "]";

        importarYEsperar(fichero)
                .andExpect(jsonPath("$.status").value("COMPLETADA"))
                .andExpect(jsonPath("$.importedRecords").value(2));
        assertEquals(2, contarImportadas());
    }

    @Test
    void ficheroConErroresNoGuardaNada() throws Exception {
        String fichero = "[" + registro(1, PREFIX + " activo", "https://example.com") + ","
                + registro(2, "No existe", "https://example.com") + "]";

        importarYEsperar(fichero)
                .andExpect(jsonPath("$.status").value("FALLIDA"))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0]", startsWith("Registro 2: assetNames")));
        assertEquals(0, contarImportadas());
    }

    @Test
    void urlDemasiadoLargaSeRechaza() throws Exception {
        String urlLarga = "https://example.com/" + "a".repeat(600);
        String fichero = "[" + registro(1, PREFIX + " activo", urlLarga) + "]";

        importarYEsperar(fichero)
                .andExpect(jsonPath("$.status").value("FALLIDA"))
                .andExpect(jsonPath("$.errors[0]", startsWith("Registro 1: references")));
        assertEquals(0, contarImportadas());
    }

    @Test
    void siFallaAlGuardarSeDeshaceTodo() throws Exception {
        // PostgreSQL no admite el carácter nulo en un texto: el segundo registro falla al guardar
        String fichero = "[" + registro(1, PREFIX + " activo", "https://example.com") + ","
                + registro(2, PREFIX + " activo", "https://example.com")
                        .replace("\"title\"", "\"description\":\"\\u0000\",\"title\"") + "]";

        importarYEsperar(fichero)
                .andExpect(jsonPath("$.status").value("FALLIDA"))
                .andExpect(jsonPath("$.errors[0]", containsString("se ha deshecho la importación")));
        assertEquals(0, contarImportadas());
    }

    @Test
    void soloElAdminPuedeImportar() throws Exception {
        MockMultipartFile fichero = new MockMultipartFile("file", "datos.json", "application/json", "[]".getBytes());

        mockMvc.perform(multipart("/api/imports").file(fichero)
                        .header("Authorization", "Bearer " + login(PREFIX + "_viewer")))
                .andExpect(status().isForbidden());
    }

    private String registro(int numero, String activo, String url) {
        return "{\"identifier\":\"" + PREFIX + "-" + numero + "\",\"title\":\"Prueba\","
                + "\"assetNames\":[\"" + activo + "\"],\"cvssVersion\":\"3.1\","
                + "\"vector\":\"CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H\","
                + "\"baseScore\":9.8,\"severity\":\"CRITICA\",\"status\":\"ABIERTA\","
                + "\"references\":[\"" + url + "\"]}";
    }

    /** Sube el fichero y pregunta por el estado hasta que la importación termina. */
    private ResultActions importarYEsperar(String contenido) throws Exception {
        MockMultipartFile fichero = new MockMultipartFile("file", "datos.json", "application/json",
                contenido.getBytes(StandardCharsets.UTF_8));
        ResultActions subida = mockMvc.perform(multipart("/api/imports").file(fichero)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isAccepted());
        int id = JsonPath.read(subida.andReturn().getResponse().getContentAsString(), "$.id");

        for (int intento = 0; intento < 200; intento++) {
            ResultActions consulta = mockMvc.perform(get("/api/imports/" + id)
                    .header("Authorization", "Bearer " + adminToken));
            String estado = JsonPath.read(consulta.andReturn().getResponse().getContentAsString(), "$.status");
            if (estado.equals("COMPLETADA") || estado.equals("FALLIDA")) {
                return consulta;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("La importación no ha terminado");
    }

    private int contarImportadas() {
        return jdbc.queryForObject("SELECT count(*) FROM vulnerability WHERE identifier LIKE ?",
                Integer.class, PREFIX + "%");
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
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
