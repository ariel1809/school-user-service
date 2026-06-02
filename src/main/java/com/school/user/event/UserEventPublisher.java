package com.school.user.event;

import com.school.user.domain.AppUser;
import com.school.user.domain.Permission;
import com.school.user.domain.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventPublisher {

    public static final String EXCHANGE = "school.users";

    private final RabbitTemplate rabbit;

    public void publishCreated(AppUser user, String initialPassword) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "user.created");
        event.put("id", user.getId().toString());
        event.put("email", user.getEmail());
        event.put("fullName", user.getFullName());
        event.put("initialPassword", initialPassword);
        event.put("roles", user.getRoles().stream().map(Role::getCode).collect(Collectors.toList()));
        event.put("timestamp", Instant.now().toString());
        send("user.created", event);
    }

    public void publishUpdated(AppUser user) {
        Map<String, Object> event = Map.of(
                "type", "user.updated",
                "id", user.getId().toString(),
                "email", user.getEmail(),
                "fullName", user.getFullName(),
                "enabled", user.isEnabled(),
                "timestamp", Instant.now().toString()
        );
        send("user.updated", event);
    }

    public void publishRolesChanged(AppUser user) {
        Map<String, Object> event = Map.of(
                "type", "user.roles.changed",
                "userId", user.getId().toString(),
                "roles", user.getRoles().stream().map(Role::getCode).collect(Collectors.toList()),
                "timestamp", Instant.now().toString()
        );
        send("user.roles.changed", event);
    }

    public void publishDeleted(UUID userId) {
        Map<String, Object> event = Map.of(
                "type", "user.deleted",
                "id", userId.toString(),
                "timestamp", Instant.now().toString()
        );
        send("user.deleted", event);
    }

    /**
     * Publishes the full permission set of a role so auth-service can keep its
     * role_permission_snapshots in sync and resolve effective permissions at login.
     */
    public void publishRolePermissionsChanged(Role role) {
        Map<String, Object> event = Map.of(
                "type", "role.permissions.changed",
                "roleCode", role.getCode(),
                "permissions", role.getPermissions().stream().map(Permission::getCode).collect(Collectors.toList()),
                "timestamp", Instant.now().toString()
        );
        send("role.permissions.changed", event);
    }

    public void publishRoleDeleted(String roleCode) {
        Map<String, Object> event = Map.of(
                "type", "role.deleted",
                "roleCode", roleCode,
                "timestamp", Instant.now().toString()
        );
        send("role.deleted", event);
    }

    private void send(String routingKey, Map<String, Object> event) {
        try {
            rabbit.convertAndSend(EXCHANGE, routingKey, event);
        } catch (Exception ex) {
            log.warn("Failed to publish {} event: {}", routingKey, ex.getMessage());
        }
    }

    @Configuration
    @RequiredArgsConstructor
    public static class RabbitTopology {
        @Bean
        public TopicExchange userExchange() {
            return new TopicExchange(EXCHANGE, true, false);
        }

        @Bean
        public TopicExchange auditExchange() {
            return new TopicExchange("school.audit", true, false);
        }
    }
}