package com.vulnfollowup.security;

import com.jayway.jsonpath.JsonPath;
import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.RoleName;
import com.vulnfollowup.repository.AppUserRepository;
import com.vulnfollowup.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(SeguridadTest.PruebaController.class)
class SeguridadTest {

    private static final String PASSWORD = "clave-de-prueba-123";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private AppUserRepository appUserRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void loginCorrectoDevuelveTokenYUsuario() throws Exception {
        crearUsuario("test_analyst", RoleName.ANALYST, true);

        mockMvc.perform(login("test_analyst", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.user.username").value("test_analyst"))
                .andExpect(jsonPath("$.user.role").value("ANALYST"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void loginConContrasenaIncorrectaDevuelve401() throws Exception {
        crearUsuario("test_analyst", RoleName.ANALYST, true);

        mockMvc.perform(login("test_analyst", "contrasena-equivocada"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Usuario o contraseña incorrectos"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void sinTokenDevuelve401ConElFormatoDelContrato() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.path").value("/api/auth/me"));
    }

    @Test
    void viewerPuedeLeerPeroNoEscribir() throws Exception {
        crearUsuario("test_viewer", RoleName.VIEWER, true);
        String token = obtenerToken("test_viewer");

        mockMvc.perform(get("/api/prueba/leer").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/prueba/escribir").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"))
                .andExpect(jsonPath("$.message").value("Tu rol no permite esta acción"))
                .andExpect(jsonPath("$.path").value("/api/prueba/escribir"));
    }

    @Test
    void analystPuedeEscribirPeroNoAdministrar() throws Exception {
        crearUsuario("test_analyst", RoleName.ANALYST, true);
        String token = obtenerToken("test_analyst");

        mockMvc.perform(post("/api/prueba/escribir").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/prueba/administrar").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminPuedeHacerTodo() throws Exception {
        crearUsuario("test_admin", RoleName.ADMIN, true);
        String token = obtenerToken("test_admin");

        mockMvc.perform(post("/api/prueba/escribir").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/prueba/administrar").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private AppUser crearUsuario(String username, RoleName role, boolean active) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setFullName("Usuario de prueba");
        user.setEmail(username + "@example.com");
        user.setRole(roleRepository.findByName(role).orElseThrow());
        user.setActive(active);
        return appUserRepository.save(user);
    }

    private RequestBuilder login(String username, String password) {
        return post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}");
    }

    private String obtenerToken(String username) throws Exception {
        String body = mockMvc.perform(login(username, PASSWORD))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    @RestController
    @RequestMapping("/api/prueba")
    public static class PruebaController {

        @GetMapping("/leer")
        public String leer() {
            return "ok";
        }

        @PostMapping("/escribir")
        @PreAuthorize("hasAnyRole('ANALYST', 'ADMIN')")
        public String escribir() {
            return "ok";
        }

        @PostMapping("/administrar")
        @PreAuthorize("hasRole('ADMIN')")
        public String administrar() {
            return "ok";
        }
    }
}
