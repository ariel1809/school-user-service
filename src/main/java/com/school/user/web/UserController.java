package com.school.user.web;

import com.school.common.dto.ApiResponse;
import com.school.common.dto.PageResponse;
import com.school.user.dto.*;
import com.school.user.service.UserManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserManagementService service;

    @GetMapping
    @PreAuthorize("hasAuthority('USER_READ') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<PageResponse<UserDto>> list(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        Pageable pageable = PageRequest.of(page, size, parseSort(sort));
        return ApiResponse.ok(PageResponse.from(service.list(q, pageable)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_READ') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<UserDto> get(@PathVariable UUID id) {
        return ApiResponse.ok(service.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USER_CREATE') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<UserDto> create(@Valid @RequestBody CreateUserRequest req) {
        return ApiResponse.ok(service.create(req), "User created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_UPDATE') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<UserDto> update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest req) {
        return ApiResponse.ok(service.update(id, req), "User updated");
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('USER_ASSIGN_ROLES') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<UserDto> assignRoles(@PathVariable UUID id, @Valid @RequestBody AssignRolesRequest req) {
        return ApiResponse.ok(service.assignRoles(id, req), "Roles updated");
    }

    @PostMapping("/{id}/roles/{roleId}")
    @PreAuthorize("hasAuthority('USER_ASSIGN_ROLES') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<UserDto> addRole(@PathVariable UUID id, @PathVariable UUID roleId) {
        return ApiResponse.ok(service.addRole(id, roleId), "Role granted");
    }

    @DeleteMapping("/{id}/roles/{roleId}")
    @PreAuthorize("hasAuthority('USER_ASSIGN_ROLES') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ApiResponse<UserDto> removeRole(@PathVariable UUID id, @PathVariable UUID roleId) {
        return ApiResponse.ok(service.removeRole(id, roleId), "Role revoked");
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_DELETE') or hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static Sort parseSort(String raw) {
        String[] parts = raw.split(",");
        String field = parts[0];
        Sort.Direction dir = parts.length > 1
                ? Sort.Direction.fromOptionalString(parts[1]).orElse(Sort.Direction.ASC)
                : Sort.Direction.ASC;
        return Sort.by(dir, field);
    }
}