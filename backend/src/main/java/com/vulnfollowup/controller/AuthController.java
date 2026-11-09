package com.vulnfollowup.controller;

import com.vulnfollowup.dto.LoginRequest;
import com.vulnfollowup.dto.LoginResponse;
import com.vulnfollowup.dto.UserResponse;
import com.vulnfollowup.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de autenticación, tal como están en el contrato de la A06. */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Login and current user")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Público: no necesita token. @SecurityRequirements vacío lo marca como público en Swagger. */
    @PostMapping("/login")
    @SecurityRequirements
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Devuelve el usuario del token. Lo pueden llamar los tres roles. */
    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        return authService.currentUser(authentication.getName());
    }
}
