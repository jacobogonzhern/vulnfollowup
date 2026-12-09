package com.vulnfollowup.service;

import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.dto.LoginRequest;
import com.vulnfollowup.dto.LoginResponse;
import com.vulnfollowup.dto.UserResponse;
import com.vulnfollowup.repository.AppUserRepository;
import com.vulnfollowup.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Lógica del login y de "quién soy". */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository appUserRepository;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager,
                       AppUserRepository appUserRepository,
                       JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.appUserRepository = appUserRepository;
        this.jwtService = jwtService;
    }

    /**
     * Comprueba usuario y contraseña con BCrypt y devuelve un JWT.
     * Si son incorrectos (o el usuario está desactivado) authenticate() lanza una
     * AuthenticationException, que ApiExceptionHandler convierte en un 401.
     */
    public LoginResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        AppUser user = findUser(request.getUsername());
        String token = jwtService.generateToken(user.getUsername(), user.getRole().getName());

        return new LoginResponse(token, "Bearer", jwtService.getExpiresInSeconds(), UserResponse.from(user));
    }

    /** Datos del usuario que hizo la petición (se identifica por el username del token). */
    public UserResponse currentUser(String username) {
        return UserResponse.from(findUser(username));
    }

    private AppUser findUser(String username) {
        return appUserRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }
}
