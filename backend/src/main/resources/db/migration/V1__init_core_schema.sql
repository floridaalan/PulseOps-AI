-- =============================================================================
-- PulseOps AI — V1 Core Schema (MySQL 8.4 LTS)
-- Tables: workspace_settings, users, refresh_tokens
-- =============================================================================

CREATE TABLE workspace_settings (
    id CHAR(36) NOT NULL,
    singleton_lock TINYINT NOT NULL DEFAULT 1,
    name VARCHAR(120) NOT NULL,
    environment_label VARCHAR(60) NOT NULL,
    region_label VARCHAR(60) NOT NULL,
    setup_completed BOOLEAN NOT NULL DEFAULT FALSE,
    setup_completed_at DATETIME(6) NULL,
    registration_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_workspace_singleton UNIQUE (singleton_lock),
    CONSTRAINT chk_workspace_singleton CHECK (singleton_lock = 1)
);

CREATE TABLE users (
    id CHAR(36) NOT NULL,
    email VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    avatar_initials VARCHAR(4) NOT NULL,
    last_login_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'ENGINEER', 'VIEWER')),
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'DISABLED'))
);

CREATE TABLE refresh_tokens (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens (expires_at);

INSERT INTO workspace_settings (
    id,
    singleton_lock,
    name,
    environment_label,
    region_label,
    setup_completed,
    setup_completed_at,
    registration_enabled,
    updated_at
) VALUES (
    '00000000-0000-0000-0000-000000000001',
    1,
    'PulseOps AI',
    'Production',
    'prod · us-east-1',
    FALSE,
    NULL,
    FALSE,
    CURRENT_TIMESTAMP(6)
);
