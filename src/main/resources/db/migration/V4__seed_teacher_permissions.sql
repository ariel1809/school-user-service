-- Permissions for the Teachers module (HR)

INSERT INTO permissions (id, code, display_name, description, category) VALUES
    (uuid_generate_v4(), 'TEACHER_READ',              'Lire les enseignants',           NULL, 'teachers'),
    (uuid_generate_v4(), 'TEACHER_MANAGE',            'Gérer les enseignants',          NULL, 'teachers'),
    (uuid_generate_v4(), 'TEACHER_CONTRACT_MANAGE',   'Gérer les contrats',             NULL, 'teachers');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'SUPER_ADMIN'
  AND p.code IN ('TEACHER_READ', 'TEACHER_MANAGE', 'TEACHER_CONTRACT_MANAGE')
ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'ADMIN'
  AND p.code IN ('TEACHER_READ', 'TEACHER_MANAGE', 'TEACHER_CONTRACT_MANAGE')
ON CONFLICT DO NOTHING;

-- Pedagogic manager: read/manage teachers (subjects + classrooms) but not contracts/salaries
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'PEDAGOGIC_MANAGER'
  AND p.code IN ('TEACHER_READ', 'TEACHER_MANAGE')
ON CONFLICT DO NOTHING;

-- Read-only: secretary, censor, accountant
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code IN ('SECRETARY', 'CENSOR', 'ACCOUNTANT')
  AND p.code = 'TEACHER_READ'
ON CONFLICT DO NOTHING;
