package com.school.user.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdatePermissionRequest(
        @NotBlank String displayName,
        String description,
        String category
) {}