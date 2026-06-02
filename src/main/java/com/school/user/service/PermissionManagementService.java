package com.school.user.service;

import com.school.common.exception.ConflictException;
import com.school.common.exception.ResourceNotFoundException;
import com.school.user.domain.Permission;
import com.school.user.dto.CreatePermissionRequest;
import com.school.user.dto.PermissionDto;
import com.school.user.dto.UpdatePermissionRequest;
import com.school.user.mapper.UserMapper;
import com.school.user.repository.PermissionRepository;
import com.school.user.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * CRUD over the permission catalog. A permission only enforces something when code
 * references it via {@code @PreAuthorize("hasAuthority('CODE')")}; creating a permission
 * here makes it available for composing roles but does not, by itself, protect anything.
 * Catalog mutations are therefore reserved to SUPER_ADMIN (see {@code PermissionController}).
 */
@Service
@RequiredArgsConstructor
public class PermissionManagementService {

    private final PermissionRepository permRepo;
    private final RoleRepository roleRepo;
    private final UserMapper mapper;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public List<PermissionDto> list() {
        return permRepo.findAll().stream().map(mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public PermissionDto get(UUID id) {
        return permRepo.findById(id).map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Permission", id));
    }

    @Transactional
    public PermissionDto create(CreatePermissionRequest req) {
        if (permRepo.findByCode(req.code()).isPresent()) {
            throw new ConflictException("PERMISSION_CODE_TAKEN", "Permission code already exists");
        }
        Permission permission = Permission.builder()
                .code(req.code())
                .displayName(req.displayName())
                .description(req.description())
                .category(req.category())
                .build();
        permission = permRepo.save(permission);
        audit.record("PERMISSION_CREATED", "Permission", permission.getId().toString(), null, mapper.toDto(permission));
        return mapper.toDto(permission);
    }

    @Transactional
    public PermissionDto update(UUID id, UpdatePermissionRequest req) {
        Permission permission = permRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Permission", id));
        PermissionDto before = mapper.toDto(permission);
        // The code is intentionally immutable: it is the contract enforced by @PreAuthorize.
        permission.setDisplayName(req.displayName());
        permission.setDescription(req.description());
        permission.setCategory(req.category());
        audit.record("PERMISSION_UPDATED", "Permission", id.toString(), before, mapper.toDto(permission));
        return mapper.toDto(permission);
    }

    @Transactional
    public void delete(UUID id) {
        Permission permission = permRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Permission", id));
        long usedBy = roleRepo.countByPermissionsCode(permission.getCode());
        if (usedBy > 0) {
            throw new ConflictException("PERMISSION_IN_USE",
                    "Permission is still attached to " + usedBy + " role(s); detach it first");
        }
        permRepo.delete(permission);
        audit.record("PERMISSION_DELETED", "Permission", id.toString(), mapper.toDto(permission), null);
    }
}