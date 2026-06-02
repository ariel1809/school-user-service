package com.school.user.dto;

import lombok.Builder;

import java.util.UUID;

@Builder
public record PermissionDto(
        UUID id,
        String code,
        String displayName,
        String description,
        String category
) {}