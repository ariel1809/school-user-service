-- User service schema: RBAC + audit logs

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE permissions (
    id              uuid PRIMARY KEY,
    code            VARCHAR(100) NOT NULL,
    display_name    VARCHAR(200) NOT NULL,
    description     VARCHAR(500),
    category        VARCHAR(50),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      uuid,
    updated_at      TIMESTAMPTZ,
    updated_by      uuid,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_permissions_code UNIQUE (code)
);

CREATE TABLE roles (
    id              uuid PRIMARY KEY,
    code            VARCHAR(50) NOT NULL,
    display_name    VARCHAR(200) NOT NULL,
    description     VARCHAR(500),
    is_system       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      uuid,
    updated_at      TIMESTAMPTZ,
    updated_by      uuid,
    version         BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_roles_code UNIQUE (code)
);

CREATE TABLE role_permissions (
    role_id         uuid NOT NULL REFERENCES roles(id)       ON DELETE CASCADE,
    permission_id   uuid NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    CONSTRAINT pk_role_permissions PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE users (
    id              uuid PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    full_name       VARCHAR(200),
    phone           VARCHAR(50),
    avatar_url      VARCHAR(500),
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      uuid,
    updated_at      TIMESTAMPTZ,
    updated_by      uuid,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX uk_users_email ON users (LOWER(email));

CREATE TABLE user_roles (
    user_id         uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id         uuid NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role_id)
);

CREATE TABLE audit_logs (
    id              uuid PRIMARY KEY,
    actor_user_id   uuid,
    actor_email     VARCHAR(255),
    action          VARCHAR(100) NOT NULL,
    entity_type     VARCHAR(100),
    entity_id       VARCHAR(100),
    old_value       TEXT,
    new_value       TEXT,
    ip_address      VARCHAR(64),
    user_agent      VARCHAR(500),
    request_id      VARCHAR(100),
    occurred_at     TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_audit_user ON audit_logs (actor_user_id);
CREATE INDEX idx_audit_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_at ON audit_logs (occurred_at DESC);