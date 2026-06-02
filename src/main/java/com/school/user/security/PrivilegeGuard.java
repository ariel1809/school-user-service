package com.school.user.security;

import com.school.common.exception.ForbiddenException;
import com.school.common.security.AuthenticatedUser;
import com.school.user.domain.AppUser;
import com.school.user.domain.Permission;
import com.school.user.domain.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Enforces privilege-escalation guardrails for role/permission/user administration.
 * <p>
 * Coarse access (who may call an endpoint at all) is handled by {@code @PreAuthorize}.
 * This guard adds the fine-grained rules that {@code @PreAuthorize} cannot express:
 * <ul>
 *   <li>Only a SUPER_ADMIN may grant/revoke the SUPER_ADMIN role.</li>
 *   <li>You cannot grant a permission you do not hold yourself ("no privilege escalation").</li>
 *   <li>Only a SUPER_ADMIN may manage an account that holds SUPER_ADMIN.</li>
 *   <li>Built-in system roles cannot be structurally modified (handled in services too).</li>
 * </ul>
 * A SUPER_ADMIN bypasses these checks (it implicitly holds every permission).
 */
@Component
public class PrivilegeGuard {

    public static final String SUPER_ADMIN = "SUPER_ADMIN";

    /** The current authenticated actor, as injected by the gateway header filter. */
    public AuthenticatedUser currentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser u) {
            return u;
        }
        throw new ForbiddenException("No authenticated principal in context");
    }

    public boolean isSuperAdmin() {
        AuthenticatedUser a = currentActor();
        return a.getRoles() != null && a.getRoles().contains(SUPER_ADMIN);
    }

    /**
     * Refuses any permission the actor does not personally hold (super admin bypasses).
     * This is the core anti-escalation rule: an admin cannot mint a role more powerful
     * than themselves, nor grant such permissions to a role.
     */
    public void ensureCanGrantPermissions(Collection<String> permissionCodes) {
        if (isSuperAdmin() || permissionCodes == null || permissionCodes.isEmpty()) return;
        Set<String> mine = currentActor().getPermissions();
        List<String> missing = permissionCodes.stream()
                .filter(p -> mine == null || !mine.contains(p))
                .toList();
        if (!missing.isEmpty()) {
            throw new ForbiddenException(
                    "You cannot grant permissions you do not hold yourself: " + String.join(", ", missing));
        }
    }

    public void ensureCanGrantPermissionEntities(Collection<Permission> permissions) {
        ensureCanGrantPermissions(permissions.stream().map(Permission::getCode).collect(Collectors.toSet()));
    }

    /** Only a super admin may attach/detach the SUPER_ADMIN role. */
    public void ensureCanManageSuperAdminRole(String roleCode) {
        if (SUPER_ADMIN.equals(roleCode) && !isSuperAdmin()) {
            throw new ForbiddenException("Only a super admin can assign or revoke the SUPER_ADMIN role");
        }
    }

    /**
     * Assigning a role implicitly grants all of its permissions, so the actor must be
     * allowed to grant each of them, and only a super admin may hand out SUPER_ADMIN.
     */
    public void ensureCanAssignRole(Role role) {
        ensureCanManageSuperAdminRole(role.getCode());
        ensureCanGrantPermissionEntities(role.getPermissions());
    }

    /** A non-super-admin may not modify or delete an account that holds SUPER_ADMIN. */
    public void ensureCanManageUser(AppUser target) {
        boolean targetIsSuperAdmin = target.getRoles() != null && target.getRoles().stream()
                .anyMatch(r -> SUPER_ADMIN.equals(r.getCode()));
        if (targetIsSuperAdmin && !isSuperAdmin()) {
            throw new ForbiddenException("Only a super admin can manage a super admin account");
        }
    }
}