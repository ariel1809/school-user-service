-- Seed default permissions and system roles.
-- These roles are flagged is_system = TRUE and cannot be deleted via the UI.

-- Permissions
INSERT INTO permissions (id, code, display_name, description, category) VALUES
    (uuid_generate_v4(), 'USER_READ',          'Lire les utilisateurs',           NULL, 'users'),
    (uuid_generate_v4(), 'USER_CREATE',        'Créer un utilisateur',            NULL, 'users'),
    (uuid_generate_v4(), 'USER_UPDATE',        'Modifier un utilisateur',         NULL, 'users'),
    (uuid_generate_v4(), 'USER_DELETE',        'Supprimer un utilisateur',        NULL, 'users'),
    (uuid_generate_v4(), 'USER_ASSIGN_ROLES',  'Affecter des rôles',              NULL, 'users'),

    (uuid_generate_v4(), 'ROLE_READ',          'Lire les rôles',                  NULL, 'roles'),
    (uuid_generate_v4(), 'ROLE_CREATE',        'Créer un rôle',                   NULL, 'roles'),
    (uuid_generate_v4(), 'ROLE_UPDATE',        'Modifier un rôle',                NULL, 'roles'),
    (uuid_generate_v4(), 'ROLE_DELETE',        'Supprimer un rôle',               NULL, 'roles'),

    (uuid_generate_v4(), 'AUDIT_READ',         'Consulter le journal d''audit',   NULL, 'audit'),

    (uuid_generate_v4(), 'CONFIG_READ',        'Lire la configuration',           NULL, 'config'),
    (uuid_generate_v4(), 'CONFIG_UPDATE',      'Modifier la configuration',       NULL, 'config'),

    (uuid_generate_v4(), 'ACADEMIC_READ',      'Lire les éléments académiques',   NULL, 'academic'),
    (uuid_generate_v4(), 'ACADEMIC_MANAGE',    'Gérer les éléments académiques',  NULL, 'academic');

-- System roles
INSERT INTO roles (id, code, display_name, description, is_system) VALUES
    (uuid_generate_v4(), 'SUPER_ADMIN',          'Super Administrateur',  'Accès complet sans restriction', TRUE),
    (uuid_generate_v4(), 'ADMIN',                'Administrateur',        'Administration générale',         TRUE),
    (uuid_generate_v4(), 'ACCOUNTANT',           'Comptable',             'Gestion financière',              TRUE),
    (uuid_generate_v4(), 'PEDAGOGIC_MANAGER',    'Responsable pédagogique', 'Suivi pédagogique',             TRUE),
    (uuid_generate_v4(), 'TEACHER',              'Enseignant',            'Saisie notes, emplois du temps',  TRUE),
    (uuid_generate_v4(), 'SECRETARY',            'Secrétaire',            'Secrétariat administratif',       TRUE),
    (uuid_generate_v4(), 'CENSOR',               'Censeur',               'Discipline et organisation',      TRUE),
    (uuid_generate_v4(), 'SUPERVISOR',           'Surveillant',           'Surveillance des élèves',         TRUE);

-- Grant all permissions to SUPER_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'SUPER_ADMIN';

-- Grant a sensible subset to ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r CROSS JOIN permissions p
WHERE r.code = 'ADMIN'
  AND p.code IN (
    'USER_READ', 'USER_CREATE', 'USER_UPDATE', 'USER_ASSIGN_ROLES',
    'ROLE_READ',
    'AUDIT_READ',
    'CONFIG_READ', 'CONFIG_UPDATE',
    'ACADEMIC_READ', 'ACADEMIC_MANAGE'
  );