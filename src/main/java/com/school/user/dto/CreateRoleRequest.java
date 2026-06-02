package com.school.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Set;
import java.util.UUID;

public record CreateRoleRequest(
        @NotBlank @Pattern(regexp = "[A-Z][A-Z0-9_]{1,49}",
                message = "code must be UPPER_SNAKE_CASE, 2-50 chars") String code,
        @NotBlank String displayName,
        String description,
        Set<UUID> permissionIds
) {}