package com.vulnfollowup.security;

import com.vulnfollowup.domain.RoleName;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

        int inicioFirma = token.lastIndexOf('.') + 1;
        char primera = token.charAt(inicioFirma);
        String manipulado = token.substring(0, inicioFirma) + (primera == 'A' ? 'B' : 'A')
                + token.substring(inicioFirma + 1);

        assertThrows(JwtException.class, () -> jwtService.extractUsername(manipulado));
    }
}
