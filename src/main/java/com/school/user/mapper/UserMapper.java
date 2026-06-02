package com.school.user.mapper;

import com.school.user.domain.AppUser;
import com.school.user.domain.Permission;
import com.school.user.domain.Role;
import com.school.user.dto.PermissionDto;
import com.school.user.dto.RoleDto;
import com.school.user.dto.UserDto;
import org.mapstruct.Mapper;

import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface UserMapper {

    default UserDto toDto(AppUser user) {
        if (user == null) return null;
        Set<RoleDto> roles = user.getRoles() == null ? Set.of() :
                user.getRoles().stream().map(this::toDto).collect(Collectors.toSet());
        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .enabled(user.isEnabled())
                .roles(roles)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    default RoleDto toDto(Role role) {
        if (role == null) return null;
        Set<PermissionDto> perms = role.getPermissions() == null ? Set.of() :
                role.getPermissions().stream().map(this::toDto).collect(Collectors.toSet());
        return RoleDto.builder()
                .id(role.getId())
                .code(role.getCode())
                .displayName(role.getDisplayName())
                .description(role.getDescription())
                .system(role.isSystem())
                .permissions(perms)
                .build();
    }

    default PermissionDto toDto(Permission p) {
        if (p == null) return null;
        return PermissionDto.builder()
                .id(p.getId())
                .code(p.getCode())
                .displayName(p.getDisplayName())
                .description(p.getDescription())
                .category(p.getCategory())
                .build();
    }
}