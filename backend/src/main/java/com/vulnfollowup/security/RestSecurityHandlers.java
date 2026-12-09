package com.vulnfollowup.security;

import com.vulnfollowup.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

/**
 * Respuestas de error de la seguridad con el formato ErrorResponse del contrato (A06):
 *  - 401 cuando falta el token, no es válido o ha caducado.
 *  - 403 cuando el usuario está autenticado pero su rol no permite la acción.
 */
@Component
public class RestSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    public RestSecurityHandlers(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    /** Se llama cuando alguien sin autenticar entra en un endpoint protegido: 401. */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        write(response, ErrorResponse.of(HttpStatus.UNAUTHORIZED,
                "Necesitas iniciar sesión: falta el token, no es válido o ha caducado",
                request.getRequestURI()));
    }

    /** Se llama cuando un usuario autenticado no tiene el rol necesario: 403. */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        write(response, ErrorResponse.of(HttpStatus.FORBIDDEN,
                "Tu rol no permite esta acción",
                request.getRequestURI()));
    }

    private void write(HttpServletResponse response, ErrorResponse body) throws IOException {
        response.setStatus(body.getStatus());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8"); // para las tildes de los mensajes
        response.getWriter().write(jsonMapper.writeValueAsString(body));
    }
}
