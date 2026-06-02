package com.school.user.web;

import com.school.common.dto.ApiResponse;
import com.school.common.dto.PageResponse;
import com.school.user.domain.AuditLog;
import com.school.user.dto.AuditLogDto;
import com.school.user.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditLogRepository repo;

    @GetMapping
    @PreAuthorize("hasAuthority('AUDIT_READ') or hasRole('SUPER_ADMIN')")
    public ApiResponse<PageResponse<AuditLogDto>> list(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt"));
        var result = (userId != null)
                ? repo.findByActorUserId(userId, pageable)
                : (entityType != null && entityId != null)
                    ? repo.findByEntityTypeAndEntityId(entityType, entityId, pageable)
                    : (from != null && to != null)
                        ? repo.findByOccurredAtBetween(from, to, pageable)
                        : repo.findAll(pageable);
        return ApiResponse.ok(PageResponse.from(result.map(this::toDto)));
    }

    private AuditLogDto toDto(AuditLog a) {
        return AuditLogDto.builder()
                .id(a.getId())
                .actorUserId(a.getActorUserId())
                .actorEmail(a.getActorEmail())
                .action(a.getAction())
                .entityType(a.getEntityType())
                .entityId(a.getEntityId())
                .oldValue(a.getOldValue())
                .newValue(a.getNewValue())
                .ipAddress(a.getIpAddress())
                .userAgent(a.getUserAgent())
                .requestId(a.getRequestId())
                .occurredAt(a.getOccurredAt())
                .build();
    }
}