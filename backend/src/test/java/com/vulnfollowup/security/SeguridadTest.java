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

/**
 * Pruebas de la A05: login, token, errores 401/403 y permisos por rol.
 *
 * Cada test crea sus propios usuarios (con contraseñas de usar y tirar) y @Transactional deshace
 * los cambios al terminar, así no dependen de los usuarios de la migración V2 ni dejan datos.
 *
 * Todavía no hay endpoints protegidos por rol, así que se añade un controlador solo para las
 * pruebas (PruebaController) con un endpoint de lectura y otro de escritura.
 */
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

    // ---------------------------------------------------------------- login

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
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist()); // el hash nunca sale del servidor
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
    void loginConUsuarioInexistenteDevuelveElMismoError() throws Exception {
        mockMvc.perform(login("no_existe", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void loginConUsuarioDesactivadoDevuelve401() throws Exception {
        crearUsuario("test_baja", RoleName.VIEWER, false);

        mockMvc.perform(login("test_baja", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void loginSinDatosDevuelve400ConDetalles() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details.length()").value(2));
    }

    // ---------------------------------------------------------------- token y /me

    @Test
    void meConTokenValidoDevuelveElUsuario() throws Exception {
        crearUsuario("test_viewer", RoleName.VIEWER, true);
        String token = obtenerToken("test_viewer");

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("test_viewer"))
                .andExpect(jsonPath("$.role").value("VIEWER"))
                .andExpect(jsonPath("$.active").value(true));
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
    void conUnTokenInventadoDevuelve401() throws Exception {
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer esto.no.es.un.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void siSeDesactivaAlUsuarioSuTokenDejaDeFuncionar() throws Exception {
        AppUser user = crearUsuario("test_baja_luego", RoleName.ANALYST, true);
        String token = obtenerToken("test_baja_luego");

        user.setActive(false);
        appUserRepository.save(user);

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- rutas públicas

    @Test
    void healthEsPublico() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void elContratoOpenApiEsPublico() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- permisos por rol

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

    // ---------------------------------------------------------------- ayudas

    private AppUser crearUsuario(String username, RoleName role, boolean active) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD)); // se guarda el hash, como en producción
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

    /** Controlador solo para las pruebas: simula endpoints protegidos por rol. */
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
