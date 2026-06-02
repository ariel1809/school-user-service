package com.school.user.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateUserRequest(
        @NotBlank String fullName,
        String phone,
        String avatarUrl,
        Boolean enabled
) {}