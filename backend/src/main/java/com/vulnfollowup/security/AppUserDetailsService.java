package com.vulnfollowup.security;

import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.repository.AppUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Le explica a Spring Security cómo buscar un usuario en nuestra base de datos.
 * Se usa en el login (para comprobar la contraseña) y en el filtro JWT (para cargar el usuario).
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    public AppUserDetailsService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        return User.withUsername(user.getUsername())
                .password(user.getPasswordHash())                         // hash BCrypt, nunca la contraseña
                .authorities("ROLE_" + user.getRole().getName().name())   // ROLE_ADMIN, ROLE_ANALYST, ROLE_VIEWER
                .disabled(!user.isActive())                               // un usuario desactivado no entra
                .build();
    }
}
