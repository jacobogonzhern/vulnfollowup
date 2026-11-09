package com.vulnfollowup.repository;

import com.vulnfollowup.domain.Role;
import com.vulnfollowup.domain.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Short> {

    // Spring genera el SQL a partir del nombre del método
    Optional<Role> findByName(RoleName name);
}
