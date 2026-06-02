package com.school.user.repository;

import com.school.user.domain.Role;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    @EntityGraph(attributePaths = "permissions")
    Optional<Role> findWithPermissionsById(UUID id);

    Optional<Role> findByCode(String code);

    @Query("select distinct r from Role r left join fetch r.permissions")
    List<Role> findAllWithPermissions();

    /** Number of roles that currently include the given permission code. */
    long countByPermissionsCode(String permissionCode);

    @EntityGraph(attributePaths = "permissions")
    List<Role> findAllByIdIn(Set<UUID> ids);

    boolean existsByCode(String code);
}