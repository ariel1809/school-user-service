package com.school.user.web;

import com.school.common.dto.ApiResponse;
import com.school.user.dto.CreatePermissionRequest;
import com.school.user.dto.PermissionDto;
import com.school.user.dto.UpdatePermissionRequest;
import com.school.user.service.PermissionManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * The permission catalog. Reading is open to administrators (needed to compose roles).
 * Mutations are reserved to SUPER_ADMIN: a permission is meaningful only once code
 * enforces it via {@code @PreAuthorize}, so the catalog is a platform-level concern.
 */
@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionManagementService service;

    @GetMapping
    @PreAuthorize("hasAuthority('PERMISSION_READ') or hasAuthority('ROLE_READ') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<List<PermissionDto>> list() {
        return ApiResponse.ok(service.list());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PERMISSION_READ') or hasAuthority('ROLE_READ') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<PermissionDto> get(@PathVariable UUID id) {
        return ApiResponse.ok(service.get(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<PermissionDto> create(@Valid @RequestBody CreatePermissionRequest req) {
        return ApiResponse.ok(service.create(req), "Permission created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<PermissionDto> update(@PathVariable UUID id, @Valid @RequestBody UpdatePermissionRequest req) {
        return ApiResponse.ok(service.update(id, req), "Permission updated");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}