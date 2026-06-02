package com.school.user.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record AuditLogDto(
        UUID id,
        UUID actorUserId,
        String actorEmail,
        String action,
        String entityType,
        String entityId,
        String oldValue,
        String newValue,
        String ipAddress,
        String userAgent,
        String requestId,
        Instant occurredAt
) {}