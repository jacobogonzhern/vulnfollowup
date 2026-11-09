package com.vulnfollowup.security;

import com.vulnfollowup.domain.RoleName;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Pruebas del servicio JWT. No arrancan Spring: son rápidas y no usan la base de datos. */
class JwtServiceTest {

    private static final String SECRET = "una-clave-de-prueba-de-mas-de-32-caracteres";

    @Test
    void unTokenGeneradoSeValidaYDevuelveElUsuario() {
        JwtService jwtService = new JwtService(SECRET, 60);

        String token = jwtService.generateToken("analyst1", RoleName.ANALYST);

        assertEquals("analyst1", jwtService.extractUsername(token));
    }

    @Test
    void unTokenManipuladoSeRechaza() {
        JwtService jwtService = new JwtService(SECRET, 60);
        String token = jwtService.generateToken("viewer1", RoleName.VIEWER);

        // Se cambia la última letra de la firma: la firma ya no coincide
        char last = token.charAt(token.length() - 1);
        String manipulado = token.substring(0, token.length() - 1) + (last == 'A' ? 'B' : 'A');

        assertThrows(JwtException.class, () -> jwtService.extractUsername(manipulado));
    }

    @Test
    void unTokenFirmadoConOtraClaveSeRechaza() {
        String token = new JwtService(SECRET, 60).generateToken("admin1", RoleName.ADMIN);
        JwtService otroServidor = new JwtService("otra-clave-distinta-de-mas-de-32-caracteres", 60);

        assertThrows(JwtException.class, () -> otroServidor.extractUsername(token));
    }

    @Test
    void unTokenCaducadoSeRechaza() {
        // Caducidad negativa: el token nace ya caducado
        JwtService jwtService = new JwtService(SECRET, -1);
        String token = jwtService.generateToken("admin1", RoleName.ADMIN);

        assertThrows(JwtException.class, () -> jwtService.extractUsername(token));
    }

    @Test
    void unaClaveDemasiadoCortaHaceFallarElArranque() {
        assertThrows(IllegalStateException.class, () -> new JwtService("cambia_esto", 60));
    }

    @Test
    void laCaducidadSeDevuelveEnSegundos() {
        assertEquals(3600, new JwtService(SECRET, 60).getExpiresInSeconds());
    }
}
