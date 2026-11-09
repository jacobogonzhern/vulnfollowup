package com.vulnfollowup.security;

import com.vulnfollowup.domain.RoleName;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Crea y comprueba los tokens JWT.
 *
 * Un JWT es un texto con tres partes: quién eres (username), qué rol tienes y cuándo caduca,
 * todo firmado con una clave secreta. Si alguien cambia una letra, la firma deja de coincidir
 * y el token se rechaza. La clave viene del .env (JWT_SECRET), nunca está en el código.
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMinutes;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            // HS256 exige una clave de al menos 256 bits (32 caracteres)
            throw new IllegalStateException(
                    "JWT_SECRET debe tener al menos 32 caracteres. Revisa tu archivo .env");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expirationMinutes = expirationMinutes;
    }

    /** Genera un token firmado para el usuario, con su rol y una caducidad corta. */
    public String generateToken(String username, RoleName role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim("role", role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expirationMinutes, ChronoUnit.MINUTES)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Comprueba la firma y la caducidad y devuelve el username del token.
     * Si el token está manipulado, mal formado o caducado lanza una JwtException.
     */
    public String extractUsername(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    /** Segundos que dura un token (se devuelve al cliente en el login). */
    public long getExpiresInSeconds() {
        return expirationMinutes * 60;
    }
}
