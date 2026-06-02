package com.school.user.web;

import com.school.common.dto.ApiResponse;
import com.school.user.dto.CreateRoleRequest;
import com.school.user.dto.RoleDto;
import com.school.user.dto.UpdateRoleRequest;
import com.school.user.service.RoleManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleManagementService service;

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_READ') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<List<RoleDto>> list() {
        return ApiResponse.ok(service.list());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_READ') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<RoleDto> get(@PathVariable UUID id) {
        return ApiResponse.ok(service.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_CREATE') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<RoleDto> create(@Valid @RequestBody CreateRoleRequest req) {
        return ApiResponse.ok(service.create(req), "Role created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_UPDATE') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<RoleDto> update(@PathVariable UUID id, @Valid @RequestBody UpdateRoleRequest req) {
        return ApiResponse.ok(service.update(id, req), "Role updated");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_DELETE') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/permissions/{permissionId}")
    @PreAuthorize("hasAuthority('ROLE_UPDATE') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<RoleDto> grantPermission(@PathVariable UUID id, @PathVariable UUID permissionId) {
        return ApiResponse.ok(service.grantPermission(id, permissionId), "Permission granted");
    }

    @DeleteMapping("/{id}/permissions/{permissionId}")
    @PreAuthorize("hasAuthority('ROLE_UPDATE') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<RoleDto> revokePermission(@PathVariable UUID id, @PathVariable UUID permissionId) {
        return ApiResponse.ok(service.revokePermission(id, permissionId), "Permission revoked");
    }
}