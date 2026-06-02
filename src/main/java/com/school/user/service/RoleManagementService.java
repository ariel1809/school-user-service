package com.school.user.service;

import com.school.common.exception.BusinessException;
import com.school.common.exception.ConflictException;
import com.school.common.exception.ResourceNotFoundException;
import com.school.user.domain.Permission;
import com.school.user.domain.Role;
import com.school.user.dto.CreateRoleRequest;
import com.school.user.dto.PermissionDto;
import com.school.user.dto.RoleDto;
import com.school.user.dto.UpdateRoleRequest;
import com.school.user.event.UserEventPublisher;
import com.school.user.mapper.UserMapper;
import com.school.user.repository.PermissionRepository;
import com.school.user.repository.RoleRepository;
import com.school.user.security.PrivilegeGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoleManagementService {

    private final RoleRepository roleRepo;
    private final PermissionRepository permRepo;
    private final UserMapper mapper;
    private final AuditService audit;
    private final UserEventPublisher events;
    private final PrivilegeGuard guard;

    @Transactional(readOnly = true)
    public List<RoleDto> list() {
        return roleRepo.findAll().stream().map(mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public RoleDto get(UUID id) {
        return roleRepo.findWithPermissionsById(id)
                .map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Role", id));
    }

    @Transactional
    public RoleDto create(CreateRoleRequest req) {
        if (roleRepo.existsByCode(req.code())) {
            throw new ConflictException("ROLE_CODE_TAKEN", "Role code already exists");
        }
        Set<Permission> permissions = resolvePermissions(req.permissionIds());
        guard.ensureCanGrantPermissionEntities(permissions);
        Role role = Role.builder()
                .code(req.code())
                .displayName(req.displayName())
                .description(req.description())
                .system(false)
                .permissions(permissions)
                .build();
        role = roleRepo.save(role);
        audit.record("ROLE_CREATED", "Role", role.getId().toString(), null, mapper.toDto(role));
        events.publishRolePermissionsChanged(role);
        return mapper.toDto(role);
    }

    @Transactional
    public RoleDto update(UUID id, UpdateRoleRequest req) {
        Role role = roleRepo.findWithPermissionsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", id));
        if (role.isSystem()) {
            throw new BusinessException("ROLE_IS_SYSTEM", "System roles cannot be modified");
        }
        RoleDto before = mapper.toDto(role);
        role.setDisplayName(req.displayName());
        role.setDescription(req.description());
        if (req.permissionIds() != null) {
            Set<Permission> permissions = resolvePermissions(req.permissionIds());
            guard.ensureCanGrantPermissionEntities(permissions);
            role.getPermissions().clear();
            role.getPermissions().addAll(permissions);
        }
        audit.record("ROLE_UPDATED", "Role", role.getId().toString(), before, mapper.toDto(role));
        events.publishRolePermissionsChanged(role);
        return mapper.toDto(role);
    }

    @Transactional
    public void delete(UUID id) {
        Role role = roleRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", id));
        if (role.isSystem()) {
            throw new BusinessException("ROLE_IS_SYSTEM", "System roles cannot be deleted");
        }
        String code = role.getCode();
        roleRepo.delete(role);
        audit.record("ROLE_DELETED", "Role", id.toString(), mapper.toDto(role), null);
        events.publishRoleDeleted(code);
    }

    /** Grants a single permission to a role (idempotent). */
    @Transactional
    public RoleDto grantPermission(UUID roleId, UUID permissionId) {
        Role role = requireMutableRole(roleId);
        Permission permission = permRepo.findById(permissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Permission", permissionId));
        guard.ensureCanGrantPermissionEntities(Set.of(permission));
        RoleDto before = mapper.toDto(role);
        role.getPermissions().add(permission);
        audit.record("ROLE_PERMISSION_GRANTED", "Role", roleId.toString(), before, mapper.toDto(role));
        events.publishRolePermissionsChanged(role);
        return mapper.toDto(role);
    }

    /** Revokes a single permission from a role (idempotent). */
    @Transactional
    public RoleDto revokePermission(UUID roleId, UUID permissionId) {
        Role role = requireMutableRole(roleId);
        Permission permission = permRepo.findById(permissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Permission", permissionId));
        RoleDto before = mapper.toDto(role);
        role.getPermissions().removeIf(p -> p.getId().equals(permission.getId()));
        audit.record("ROLE_PERMISSION_REVOKED", "Role", roleId.toString(), before, mapper.toDto(role));
        events.publishRolePermissionsChanged(role);
        return mapper.toDto(role);
    }

    @Transactional(readOnly = true)
    public List<PermissionDto> listPermissions() {
        return permRepo.findAll().stream().map(mapper::toDto).toList();
    }

    private Role requireMutableRole(UUID roleId) {
        Role role = roleRepo.findWithPermissionsById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role", roleId));
        if (role.isSystem()) {
            throw new BusinessException("ROLE_IS_SYSTEM", "System roles cannot be modified");
        }
        return role;
    }

    private Set<Permission> resolvePermissions(Set<UUID> ids) {
        if (ids == null || ids.isEmpty()) return new HashSet<>();
        List<Permission> found = permRepo.findAllById(ids);
        if (found.size() != ids.size()) {
            throw new ResourceNotFoundException("One or more permissions were not found");
        }
        return new HashSet<>(found);
    }
}