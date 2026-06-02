package com.school.user.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Set;
import java.util.UUID;

public record UpdateRoleRequest(
        @NotBlank String displayName,
        String description,
        Set<UUID> permissionIds
) {}