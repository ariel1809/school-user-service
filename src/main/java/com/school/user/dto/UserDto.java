package com.school.user.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Builder
public record UserDto(
        UUID id,
        String email,
        String fullName,
        String phone,
        String avatarUrl,
        boolean enabled,
        Set<RoleDto> roles,
        Instant createdAt,
        Instant updatedAt
) {}