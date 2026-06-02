package com.school.user.repository;

import com.school.user.domain.AppUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<AppUser> findWithRolesById(UUID id);

    @EntityGraph(attributePaths = {"roles"})
    Page<AppUser> findAllByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(
            String email, String name, Pageable pageable);

    boolean existsByEmailIgnoreCase(String email);

    Optional<AppUser> findByEmailIgnoreCase(String email);

    /** Number of users currently holding the given role code (used to protect the last super admin). */
    long countByRolesCode(String roleCode);
}