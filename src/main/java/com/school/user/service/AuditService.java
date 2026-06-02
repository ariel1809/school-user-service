package com.school.user.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.common.security.AuthenticatedUser;
import com.school.common.util.RequestContext;
import com.school.user.domain.AuditLog;
import com.school.user.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repo;
    private final ObjectMapper mapper;

    /**
     * Synchronous record for any local mutation done by user-service itself.
     */
    public void record(String action, String entityType, String entityId,
                       Object oldValue, Object newValue) {
        AuthenticatedUser user = currentUser();
        AuditLog log = AuditLog.builder()
                .actorUserId(user == null ? null : user.getId())
                .actorEmail(user == null ? null : user.getEmail())
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .oldValue(toJson(oldValue))
                .newValue(toJson(newValue))
                .ipAddress(RequestContext.clientIp())
                .userAgent(truncate(RequestContext.userAgent(), 500))
                .occurredAt(Instant.now())
                .build();
        repo.save(log);
    }

    /**
     * Consumes audit events from RabbitMQ. The envelope is:
     * <pre>
     *   { type, source?, userId, ipAddress, userAgent, timestamp, details: { ... } }
     * </pre>
     * Where {@code details} may carry {@code email}, {@code entityType}, {@code entityId},
     * {@code oldValue}, {@code newValue} when produced by {@code AuditPublisher}, or be
     * service-specific for legacy producers (auth-service).
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "audit.persistence", durable = "true"),
            exchange = @Exchange(value = "school.audit", type = "topic"),
            key = "audit.#"
    ))
    public void onRemoteAuditEvent(Map<String, Object> event) {
        try {
            Map<String, Object> details = asMap(event.get("details"));

            String entityType = stringOrNull(details, "entityType");
            String entityId = stringOrNull(details, "entityId");
            String oldValue = stringOrNull(details, "oldValue");
            String newValue = stringOrNull(details, "newValue");

            // Fallback: legacy auth events have no entity* / *Value fields; persist the
            // raw details map as new_value so the operator still sees the context.
            if (entityType == null && entityId == null && oldValue == null && newValue == null) {
                newValue = toJson(details);
            }

            AuditLog log = AuditLog.builder()
                    .actorUserId(parseUuid(stringOrNull(event, "userId")))
                    .actorEmail(stringOrNull(details, "email"))
                    .action(stringOrNull(event, "type"))
                    .entityType(entityType)
                    .entityId(entityId)
                    .oldValue(oldValue)
                    .newValue(newValue)
                    .ipAddress(stringOrNull(event, "ipAddress"))
                    .userAgent(truncate(stringOrNull(event, "userAgent"), 500))
                    .occurredAt(parseInstant(event.get("timestamp")))
                    .build();
            repo.save(log);
        } catch (Exception ex) {
            log.warn("Failed to persist remote audit event: {}", ex.getMessage(), ex);
        }
    }

    private AuthenticatedUser currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return auth.getPrincipal() instanceof AuthenticatedUser u ? u : null;
    }

    private String toJson(Object value) {
        if (value == null) return null;
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "\"<unserializable>\"";
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object raw) {
        return raw instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static String stringOrNull(Map<String, Object> source, String key) {
        Object v = source.get(key);
        return v == null ? null : v.toString();
    }

    private static UUID parseUuid(String raw) {
        if (raw == null) return null;
        try { return UUID.fromString(raw); } catch (IllegalArgumentException e) { return null; }
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static Instant parseInstant(Object raw) {
        if (raw instanceof String s) {
            try { return Instant.parse(s); } catch (Exception ignored) {}
        }
        return Instant.now();
    }
}