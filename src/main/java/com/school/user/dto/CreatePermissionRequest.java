package com.school.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreatePermissionRequest(
        @NotBlank @Pattern(regexp = "[A-Z][A-Z0-9_]{1,99}",
                message = "code must be UPPER_SNAKE_CASE, 2-100 chars") String code,
        @NotBlank String displayName,
        String description,
        String category
) {}