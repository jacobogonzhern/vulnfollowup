package com.vulnfollowup.repository;

import com.vulnfollowup.domain.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    // Lo usa el login (A05).
    // @EntityGraph carga el rol junto con el usuario en la misma consulta. Sin esto el rol sería
    // LAZY y daría LazyInitializationException al leerlo fuera de una transacción
    // (open-in-view está desactivado).
    @EntityGraph(attributePaths = "role")
    Optional<AppUser> findByUsername(String username);
}
