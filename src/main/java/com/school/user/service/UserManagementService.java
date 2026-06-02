package com.school.user.service;

import com.school.common.exception.BusinessException;
import com.school.common.exception.ConflictException;
import com.school.common.exception.ResourceNotFoundException;
import com.school.user.domain.AppUser;
import com.school.user.domain.Role;
import com.school.user.dto.*;
import com.school.user.event.UserEventPublisher;
import com.school.user.mapper.UserMapper;
import com.school.user.repository.AppUserRepository;
import com.school.user.repository.RoleRepository;
import com.school.user.security.PrivilegeGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserManagementService {

    private final AppUserRepository userRepo;
    private final RoleRepository roleRepo;
    private final UserMapper mapper;
    private final UserEventPublisher events;
    private final AuditService audit;
    private final PrivilegeGuard guard;

    @Transactional(readOnly = true)
    public Page<UserDto> list(String query, Pageable pageable) {
        Page<AppUser> page = (query == null || query.isBlank())
                ? userRepo.findAll(pageable)
                : userRepo.findAllByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(query, query, pageable);
        return page.map(mapper::toDto);
    }

    @Transactional(readOnly = true)
    public UserDto get(UUID id) {
        AppUser user = userRepo.findWithRolesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        return mapper.toDto(user);
    }

    @Transactional
    public UserDto create(CreateUserRequest req) {
        if (userRepo.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictException("EMAIL_TAKEN", "Email already in use");
        }
        Set<Role> roles = resolveRoles(req.roleIds());
        roles.forEach(guard::ensureCanAssignRole);
        AppUser user = AppUser.builder()
                .email(req.email().toLowerCase())
                .fullName(req.fullName())
                .phone(req.phone())
                .avatarUrl(req.avatarUrl())
                .enabled(true)
                .roles(new HashSet<>(roles))
                .build();
        user = userRepo.save(user);

        events.publishCreated(user, req.initialPassword());
        audit.record("USER_CREATED", "User", user.getId().toString(), null, mapper.toDto(user));
        return mapper.toDto(user);
    }

    @Transactional
    public UserDto update(UUID id, UpdateUserRequest req) {
        AppUser user = userRepo.findWithRolesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        guard.ensureCanManageUser(user);
        UserDto before = mapper.toDto(user);

        user.setFullName(req.fullName());
        user.setPhone(req.phone());
        user.setAvatarUrl(req.avatarUrl());
        if (req.enabled() != null) user.setEnabled(req.enabled());

        events.publishUpdated(user);
        audit.record("USER_UPDATED", "User", user.getId().toString(), before, mapper.toDto(user));
        return mapper.toDto(user);
    }

    /** Replaces the whole role set of a user (bulk editor). */
    @Transactional
    public UserDto assignRoles(UUID id, AssignRolesRequest req) {
        AppUser user = userRepo.findWithRolesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        guard.ensureCanManageUser(user);
        Set<Role> roles = resolveRoles(req.roleIds());
        roles.forEach(guard::ensureCanAssignRole);
        // Only a super admin may strip the SUPER_ADMIN role (e.g. when removing it here).
        if (hasSuperAdmin(user.getRoles()) && !hasSuperAdmin(roles)) {
            guard.ensureCanManageSuperAdminRole(PrivilegeGuard.SUPER_ADMIN);
        }
        ensureNotRemovingLastSuperAdmin(user.getRoles(), roles);

        UserDto before = mapper.toDto(user);
        user.getRoles().clear();
        user.getRoles().addAll(roles);

        events.publishRolesChanged(user);
        audit.record("USER_ROLES_CHANGED", "User", user.getId().toString(), before, mapper.toDto(user));
        return mapper.toDto(user);
    }

    /** Adds a single role to a user (idempotent). */
    @Transactional
    public UserDto addRole(UUID id, UUID roleId) {
        AppUser user = userRepo.findWithRolesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        guard.ensureCanManageUser(user);
        Role role = roleRepo.findWithPermissionsById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role", roleId));
        guard.ensureCanAssignRole(role);

        UserDto before = mapper.toDto(user);
        user.getRoles().add(role);
        events.publishRolesChanged(user);
        audit.record("USER_ROLE_GRANTED", "User", user.getId().toString(), before, mapper.toDto(user));
        return mapper.toDto(user);
    }

    /** Removes a single role from a user (idempotent). */
    @Transactional
    public UserDto removeRole(UUID id, UUID roleId) {
        AppUser user = userRepo.findWithRolesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        guard.ensureCanManageUser(user);
        Role role = roleRepo.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role", roleId));
        guard.ensureCanManageSuperAdminRole(role.getCode());
        if (PrivilegeGuard.SUPER_ADMIN.equals(role.getCode())
                && userRepo.countByRolesCode(PrivilegeGuard.SUPER_ADMIN) <= 1) {
            throw new BusinessException("LAST_SUPER_ADMIN", "Cannot remove the last super admin");
        }

        UserDto before = mapper.toDto(user);
        user.getRoles().removeIf(r -> r.getId().equals(role.getId()));
        events.publishRolesChanged(user);
        audit.record("USER_ROLE_REVOKED", "User", user.getId().toString(), before, mapper.toDto(user));
        return mapper.toDto(user);
    }

    @Transactional
    public void delete(UUID id) {
        AppUser user = userRepo.findWithRolesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
        guard.ensureCanManageUser(user);
        if (hasSuperAdmin(user.getRoles())
                && userRepo.countByRolesCode(PrivilegeGuard.SUPER_ADMIN) <= 1) {
            throw new BusinessException("LAST_SUPER_ADMIN", "Cannot delete the last super admin");
        }
        userRepo.delete(user);
        events.publishDeleted(id);
        audit.record("USER_DELETED", "User", id.toString(), mapper.toDto(user), null);
    }

    private void ensureNotRemovingLastSuperAdmin(Set<Role> current, Set<Role> resulting) {
        if (hasSuperAdmin(current) && !hasSuperAdmin(resulting)
                && userRepo.countByRolesCode(PrivilegeGuard.SUPER_ADMIN) <= 1) {
            throw new BusinessException("LAST_SUPER_ADMIN", "Cannot remove the last super admin");
        }
    }

    private static boolean hasSuperAdmin(Set<Role> roles) {
        return roles != null && roles.stream().anyMatch(r -> PrivilegeGuard.SUPER_ADMIN.equals(r.getCode()));
    }

    private Set<Role> resolveRoles(Set<UUID> ids) {
        if (ids == null || ids.isEmpty()) return Set.of();
        List<Role> found = roleRepo.findAllByIdIn(ids);
        if (found.size() != ids.size()) {
            throw new ResourceNotFoundException("One or more roles were not found");
        }
        return new HashSet<>(found);
    }

    public static Pageable defaultPageable(int page, int size) {
        return PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 200)));
    }
}