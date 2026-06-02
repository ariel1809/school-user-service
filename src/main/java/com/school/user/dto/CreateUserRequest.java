package com.school.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record CreateUserRequest(
        @Email @NotBlank String email,
        @NotBlank String fullName,
        String phone,
        String avatarUrl,
        @NotBlank @Size(min = 8, max = 128) String initialPassword,
        @NotEmpty Set<UUID> roleIds
) {}