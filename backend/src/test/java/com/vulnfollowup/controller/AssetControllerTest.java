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

    @Test
    void altaCorrectaDevuelve201ConLocationYValoresPorDefecto() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);

        crear(token, VALID_ASSET)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/assets/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("API de pagos test"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.internetExposed").value(false))
                .andExpect(jsonPath("$.provider").doesNotExist())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void sinCamposObligatoriosDevuelve400ConDetallesPorCampo() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);

        crear(token, "{\"name\":\"\",\"environment\":\"PROD\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details[*].field", hasItems("name", "type", "owner")));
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
    void losFiltrosSeCombinanEntreSi() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        crear(token, activo("zz-filtro-uno", "API", "PROD"));
        crear(token, activo("zz-filtro-dos", "SERVIDOR", "PROD"));
        crear(token, activo("zz-otro-tres", "API", "DEV"));

        mockMvc.perform(get("/api/assets").param("search", "zz-filtro").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/assets").param("search", "zz-").param("type", "API")
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/assets").param("search", "zz-").param("type", "API")
                        .param("environment", "PROD").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("zz-filtro-uno"));
    }

    @Test
    void desactivarYReactivarUnActivo() throws Exception {
        String token = tokenDe("test_analyst", RoleName.ANALYST);
        int id = idDe(crear(token, VALID_ASSET));

        mockMvc.perform(patch("/api/assets/" + id + "/status").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
        mockMvc.perform(get("/api/assets").param("status", "INACTIVE").param("search", "API de pagos test")
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(patch("/api/assets/" + id + "/status").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void viewerPuedeLeerPeroNoEscribir() throws Exception {
        String analyst = tokenDe("test_analyst", RoleName.ANALYST);
        int id = idDe(crear(analyst, VALID_ASSET));
        String viewer = tokenDe("test_viewer", RoleName.VIEWER);

        mockMvc.perform(get("/api/assets").header("Authorization", bearer(viewer)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/assets/" + id).header("Authorization", bearer(viewer)))
                .andExpect(status().isOk());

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
