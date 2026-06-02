package com.school.user.dto;

import lombok.Builder;

import java.util.Set;
import java.util.UUID;

@Builder
public record RoleDto(
        UUID id,
        String code,
        String displayName,
        String description,
        boolean system,
        Set<PermissionDto> permissions
) {}