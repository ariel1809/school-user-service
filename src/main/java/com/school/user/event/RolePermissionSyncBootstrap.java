package com.school.user.event;

import com.school.user.domain.Role;
import com.school.user.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Republishes every role's permission mapping once on startup.
 * <p>
 * Roles and their permissions are partly seeded through Flyway migrations, which do
 * not emit RabbitMQ events. Without this, auth-service would never learn the mapping
 * for the seeded system roles. The republish is idempotent (auth-service upserts), so
 * running it on every boot is safe and self-healing if events were ever missed.
 * <p>
 * Note: this relies on auth-service's durable queue {@code auth.user-sync} already being
 * bound to {@code school.users}. In a cold start where auth-service has never run, run it
 * once so the binding exists, or trigger any role change afterwards to re-propagate.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RolePermissionSyncBootstrap {

    private final RoleRepository roleRepo;
    private final UserEventPublisher events;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public void republishAll() {
        List<Role> roles = roleRepo.findAllWithPermissions();
        roles.forEach(events::publishRolePermissionsChanged);
        log.info("Republished permission mappings for {} role(s) to auth-service", roles.size());
    }
}