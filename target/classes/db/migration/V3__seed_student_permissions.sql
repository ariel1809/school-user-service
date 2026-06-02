-- Permissions for the Students module

INSERT INTO permissions (id, code, display_name, description, category) VALUES
    (uuid_generate_v4(), 'STUDENT_READ',     'Lire les élèves',              NULL, 'students'),
    (uuid_generate_v4(), 'STUDENT_MANAGE',   'Gérer les élèves',             NULL, 'students'),
    (uuid_generate_v4(), 'CLASSROOM_READ',   'Lire les classes',             NULL, 'students'),
    (uuid_generate_v4(), 'CLASSROOM_MANAGE', 'Gérer les classes',            NULL, 'students');

-- Super Admin gets the new permissions automatically
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'SUPER_ADMIN'
  AND p.code IN ('STUDENT_READ', 'STUDENT_MANAGE', 'CLASSROOM_READ', 'CLASSROOM_MANAGE')
ON CONFLICT DO NOTHING;

-- Admin: all student permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'ADMIN'
  AND p.code IN ('STUDENT_READ', 'STUDENT_MANAGE', 'CLASSROOM_READ', 'CLASSROOM_MANAGE')
ON CONFLICT DO NOTHING;

-- Secretary: read/manage students + read classrooms
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'SECRETARY'
  AND p.code IN ('STUDENT_READ', 'STUDENT_MANAGE', 'CLASSROOM_READ')
ON CONFLICT DO NOTHING;

-- Pedagogic manager: read students + manage classrooms
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'PEDAGOGIC_MANAGER'
  AND p.code IN ('STUDENT_READ', 'CLASSROOM_READ', 'CLASSROOM_MANAGE')
ON CONFLICT DO NOTHING;

-- Teachers, censors, supervisors: read-only on students + classrooms
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code IN ('TEACHER', 'CENSOR', 'SUPERVISOR')
  AND p.code IN ('STUDENT_READ', 'CLASSROOM_READ')
ON CONFLICT DO NOTHING;

-- Accountant: read-only on students (for billing)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'ACCOUNTANT'
  AND p.code = 'STUDENT_READ'
ON CONFLICT DO NOTHING;
