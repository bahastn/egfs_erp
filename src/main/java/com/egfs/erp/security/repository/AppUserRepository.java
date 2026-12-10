package com.egfs.erp.security.repository;

import com.egfs.erp.security.domain.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<AppUser> findWithRolesByUsernameIgnoreCase(String username);

    Optional<AppUser> findByUsernameIgnoreCase(String username);
}
