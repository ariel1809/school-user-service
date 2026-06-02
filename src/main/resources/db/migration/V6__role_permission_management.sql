-- Role & permission self-management.
-- 1) Add the permission-catalog capabilities (catalog mutations stay SUPER_ADMIN-only in code).
-- 2) Give the built-in ADMIN full autonomy over ROLES so the school manages itself
--    without contacting the dev team. The permission catalog itself remains a platform concern.

INSERT INTO permissions (id, code, display_name, description, category) VALUES
    (uuid_generate_v4(), 'PERMISSION_READ',   'Lire le catalogue de permissions', NULL, 'permissions'),
    (uuid_generate_v4(), 'PERMISSION_CREATE', 'Créer une permission',             NULL, 'permissions'),
    (uuid_generate_v4(), 'PERMISSION_UPDATE', 'Modifier une permission',          NULL, 'permissions'),
    (uuid_generate_v4(), 'PERMISSION_DELETE', 'Supprimer une permission',         NULL, 'permissions');

-- SUPER_ADMIN holds every capability, including the new ones.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'SUPER_ADMIN'
  AND p.code IN ('PERMISSION_READ', 'PERMISSION_CREATE', 'PERMISSION_UPDATE', 'PERMISSION_DELETE')
  AND NOT EXISTS (
    SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

-- ADMIN (the school administrator) can manage the full role lifecycle, delete users and
-- read the permission catalog. Composing roles is still bounded by the anti-escalation rule
-- ("you cannot grant a permission you do not hold yourself").
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'ADMIN'
  AND p.code IN ('ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_DELETE', 'USER_DELETE', 'PERMISSION_READ')
  AND NOT EXISTS (
    SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );