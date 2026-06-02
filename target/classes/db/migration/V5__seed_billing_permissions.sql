-- Permissions for the Billing module

INSERT INTO permissions (id, code, display_name, description, category) VALUES
    (uuid_generate_v4(), 'BILLING_READ',    'Lire la facturation',     NULL, 'billing'),
    (uuid_generate_v4(), 'BILLING_MANAGE',  'Gérer la facturation',    NULL, 'billing');

-- Super Admin and Admin get everything
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code IN ('SUPER_ADMIN', 'ADMIN')
  AND p.code IN ('BILLING_READ', 'BILLING_MANAGE')
ON CONFLICT DO NOTHING;

-- Accountant: full billing
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'ACCOUNTANT'
  AND p.code IN ('BILLING_READ', 'BILLING_MANAGE')
ON CONFLICT DO NOTHING;

-- Secretary: read-only on billing
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'SECRETARY'
  AND p.code = 'BILLING_READ'
ON CONFLICT DO NOTHING;
