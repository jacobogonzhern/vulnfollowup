package com.vulnfollowup.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de Swagger / OpenAPI.
 *
 * Swagger UI (https://localhost:8443/swagger-ui/index.html) muestra dos definiciones:
 *  - "Contrato API (A06)": el contrato acordado con web y Android (docs/api/openapi.yaml).
 *  - "API implementada": la que springdoc genera sola a partir de los controladores.
 * Cuando las dos coincidan, el backend cumple el contrato.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "VulnFollowUp API",
                version = "1.0.0",
                description = "API REST para la gestión de activos, vulnerabilidades y proveedores TIC (DORA)."
        ),
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {
}
