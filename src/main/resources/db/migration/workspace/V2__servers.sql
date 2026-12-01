CREATE TABLE IF NOT EXISTS servers (
    id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    owner_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_servers_owner_id (owner_id),
    CONSTRAINT fk_servers_owner
        FOREIGN KEY (owner_id) REFERENCES users (id)
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

CREATE TABLE server_members (
    server_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    joined_at DATETIME(6) NOT NULL,
    PRIMARY KEY (server_id, user_id),
    KEY idx_server_members_user_id (user_id),
    CONSTRAINT fk_server_members_server
        FOREIGN KEY (server_id) REFERENCES servers (id) ON DELETE CASCADE,
    CONSTRAINT fk_server_members_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

CREATE TABLE roles (
    id BIGINT NOT NULL,
    server_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    permissions BIGINT NOT NULL DEFAULT 0,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    UNIQUE KEY uk_roles_server_id_id (server_id, id),
    UNIQUE KEY uk_roles_server_name (server_id, name),
    CONSTRAINT fk_roles_server
        FOREIGN KEY (server_id) REFERENCES servers (id) ON DELETE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

CREATE TABLE member_roles (
    server_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (server_id, user_id, role_id),
    KEY idx_member_roles_user_id (user_id),
    KEY idx_member_roles_server_role (server_id, role_id),
    CONSTRAINT fk_member_roles_member
        FOREIGN KEY (server_id, user_id)
        REFERENCES server_members (server_id, user_id) ON DELETE CASCADE,
    CONSTRAINT fk_member_roles_role
        FOREIGN KEY (server_id, role_id)
        REFERENCES roles (server_id, id) ON DELETE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

SET @fk_servers_owner_exists = (
    SELECT COUNT(*)
    FROM information_schema.REFERENTIAL_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
      AND TABLE_NAME = 'servers'
      AND CONSTRAINT_NAME = 'fk_servers_owner'
);
SET @add_fk_servers_owner = IF(
    @fk_servers_owner_exists = 0,
    'ALTER TABLE servers ADD CONSTRAINT fk_servers_owner FOREIGN KEY (owner_id) REFERENCES users (id)',
    'SELECT 1'
);
PREPARE add_fk_servers_owner_stmt FROM @add_fk_servers_owner;
EXECUTE add_fk_servers_owner_stmt;
DEALLOCATE PREPARE add_fk_servers_owner_stmt;
