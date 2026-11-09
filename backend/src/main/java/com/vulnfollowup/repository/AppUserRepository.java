package com.vulnfollowup.repository;

import com.vulnfollowup.domain.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    // Lo usará el login de la A05
    Optional<AppUser> findByUsername(String username);
}
