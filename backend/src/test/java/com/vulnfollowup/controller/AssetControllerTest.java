package com.vulnfollowup.controller;

import com.jayway.jsonpath.JsonPath;
import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.RoleName;
import com.vulnfollowup.repository.AppUserRepository;
import com.vulnfollowup.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integración del CRUD de activos (A07). Recorren todo el camino real:
 * seguridad (JWT y roles) -> controlador -> servicio -> repositorio -> base de datos.
 *
 * Como en SeguridadTest, cada test crea sus propios usuarios y @Transactional deshace los cambios
 * al terminar, así que no dependen de los datos de la migración V2 ni dejan basura.
 * Necesitan la base de datos arrancada (docker compose up -d).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AssetControllerTest {

    private static final String PASSWORD = "clave-de-prueba-123";
    private static final String VALID_ASSET =
            "{\"name\":\"API de pagos test\",\"type\":\"API\",\"owner\":\"Equipo de pagos\",\"environment\":\"PROD\"}";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AppUserRepository appUserRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    // ---------------------------------------------------------------- alta (POST)

    @Test
    void altaCorrectaDevuelve201ConLocationYValoresPorDefecto() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);

        crear(token, VALID_ASSET)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/assets/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("API de pagos test"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))          // nace ACTIVE
                .andExpect(jsonPath("$.internetExposed").value(false))    // por defecto false
                .andExpect(jsonPath("$.provider").doesNotExist())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void adminTambienPuedeCrear() throws Exception {
        String token = tokenDe("test_admin", RoleName.ADMIN);

        crear(token, VALID_ASSET).andExpect(status().isCreated());
    }

    @Test
    void sinCamposObligatoriosDevuelve400ConDetallesPorCampo() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);

        crear(token, "{\"name\":\"\",\"environment\":\"PROD\"}")   // faltan name, type y owner
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details[*].field", hasItems("name", "type", "owner")));
    }

    @Test
    void nombreDemasiadoLargoDevuelve400() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        String nombreLargo = "x".repeat(121);

        crear(token, "{\"name\":\"" + nombreLargo + "\",\"type\":\"API\",\"owner\":\"a\",\"environment\":\"DEV\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("name"));
    }

    @Test
    void tipoFueraDelEnumDevuelve400() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);

        crear(token, VALID_ASSET.replace("\"API\"", "\"PATATA\""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void proveedorInexistenteDevuelve400IndicandoElCampo() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);

        crear(token, VALID_ASSET.replace("}", ",\"providerId\":999999}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("providerId"));
    }

    @Test
    void nombreRepetidoDevuelve409() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        crear(token, VALID_ASSET).andExpect(status().isCreated());

        crear(token, VALID_ASSET)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    // ---------------------------------------------------------------- consulta (GET)

    @Test
    void detalleDeUnActivoExistente() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        int id = idDe(crear(token, VALID_ASSET));

        mockMvc.perform(get("/api/assets/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.owner").value("Equipo de pagos"));
    }

    @Test
    void idInexistenteDevuelve404EnDetalleEdicionYCambioDeEstado() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);

        mockMvc.perform(get("/api/assets/999999").header("Authorization", bearer(token)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(put("/api/assets/999999").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_ASSET))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/assets/999999/status").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void listadoDevuelveLaPaginaConElFormatoDelContrato() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        crear(token, VALID_ASSET).andExpect(status().isCreated());

        mockMvc.perform(get("/api/assets").param("size", "5").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.totalPages").isNumber())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void losFiltrosSeCombinanEntreSi() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        crear(token, activo("zz-filtro-uno", "API", "PROD"));
        crear(token, activo("zz-filtro-dos", "SERVIDOR", "PROD"));
        crear(token, activo("zz-otro-tres", "API", "DEV"));

        // search: el texto tiene que aparecer en el nombre
        mockMvc.perform(get("/api/assets").param("search", "zz-filtro").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.totalElements").value(2));
        // search + type
        mockMvc.perform(get("/api/assets").param("search", "zz-").param("type", "API")
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.totalElements").value(2));
        // search + type + environment
        mockMvc.perform(get("/api/assets").param("search", "zz-").param("type", "API")
                        .param("environment", "PROD").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("zz-filtro-uno"));
    }

    // ---------------------------------------------------------------- edición (PUT) y estado (PATCH)

    @Test
    void editarCambiaLosCampos() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        int id = idDe(crear(token, VALID_ASSET));

        mockMvc.perform(put("/api/assets/" + id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"API de pagos v2\",\"type\":\"API\",\"owner\":\"Otro equipo\","
                                + "\"environment\":\"PRE\",\"internetExposed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("API de pagos v2"))
                .andExpect(jsonPath("$.owner").value("Otro equipo"))
                .andExpect(jsonPath("$.environment").value("PRE"))
                .andExpect(jsonPath("$.internetExposed").value(true));
    }

    @Test
    void editarSinCambiarElNombreNoDa409() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        int id = idDe(crear(token, VALID_ASSET));

        mockMvc.perform(put("/api/assets/" + id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_ASSET))
                .andExpect(status().isOk());
    }

    @Test
    void editarConElNombreDeOtroActivoDevuelve409() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        crear(token, activo("zz-activo-a", "API", "DEV"));
        int idB = idDe(crear(token, activo("zz-activo-b", "API", "DEV")));

        mockMvc.perform(put("/api/assets/" + idB).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(activo("zz-activo-a", "API", "DEV")))
                .andExpect(status().isConflict());
    }

    @Test
    void desactivarYReactivarUnActivo() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        int id = idDe(crear(token, VALID_ASSET));

        mockMvc.perform(patch("/api/assets/" + id + "/status").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
        // el activo sigue existiendo (no se borra) y se puede filtrar por estado
        mockMvc.perform(get("/api/assets").param("status", "INACTIVE").param("search", "API de pagos test")
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(patch("/api/assets/" + id + "/status").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void estadoSinValorDevuelve400() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        int id = idDe(crear(token, VALID_ASSET));

        mockMvc.perform(patch("/api/assets/" + id + "/status").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("status"));
    }

    // ---------------------------------------------------------------- seguridad

    @Test
    void sinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/assets")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/assets").contentType(MediaType.APPLICATION_JSON).content(VALID_ASSET))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void viewerPuedeLeerPeroNoEscribir() throws Exception {
        String analyst = tokenDe("test_analyst", RoleName.ANALYST);
        int id = idDe(crear(analyst, VALID_ASSET));
        String viewer = tokenDe("test_viewer", RoleName.VIEWER);

        // lectura: permitida
        mockMvc.perform(get("/api/assets").header("Authorization", bearer(viewer)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/assets/" + id).header("Authorization", bearer(viewer)))
                .andExpect(status().isOk());

        // escritura: prohibida (403 con el formato ErrorResponse)
        crear(viewer, activo("zz-viewer", "API", "DEV"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Tu rol no permite esta acción"));
        mockMvc.perform(put("/api/assets/" + id).header("Authorization", bearer(viewer))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_ASSET))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/assets/" + id + "/status").header("Authorization", bearer(viewer))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void noExisteElBorradoDeActivos() throws Exception {
        String token = tokenDe("test_admin", RoleName.ADMIN);
        int id = idDe(crear(token, VALID_ASSET));

        // Ni siquiera un ADMIN puede borrar: el endpoint no existe (405 Method Not Allowed)
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/assets/" + id).header("Authorization", bearer(token)))
                .andExpect(status().is4xxClientError());
    }

    // ---------------------------------------------------------------- ayudas

    private String activo(String name, String type, String environment) {
        return "{\"name\":\"" + name + "\",\"type\":\"" + type + "\",\"owner\":\"Equipo test\","
                + "\"environment\":\"" + environment + "\"}";
    }

    private ResultActions crear(String token, String json) throws Exception {
        return mockMvc.perform(post("/api/assets")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private int idDe(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    /** Crea un usuario con ese rol y devuelve su token tras hacer login de verdad. */
    private String tokenDe(String username, RoleName role) throws Exception {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setFullName("Usuario de prueba");
        user.setEmail(username + "@example.com");
        user.setRole(roleRepository.findByName(role).orElseThrow());
        user.setActive(true);
        appUserRepository.save(user);

        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
