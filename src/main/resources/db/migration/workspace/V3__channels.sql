CREATE TABLE categories (
    id BIGINT NOT NULL,
    server_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    position INT NOT NULL DEFAULT 0,
    sync_default BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    UNIQUE KEY uk_categories_server_id_id (server_id, id),
    KEY idx_categories_server_position (server_id, position),
    CONSTRAINT fk_categories_server
        FOREIGN KEY (server_id) REFERENCES servers (id) ON DELETE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

CREATE TABLE channels (
    id BIGINT NOT NULL,
    server_id BIGINT NOT NULL,
    category_id BIGINT NULL,
    name VARCHAR(100) NOT NULL,
    type ENUM('TEXT', 'ANNOUNCEMENT', 'READONLY') NOT NULL,
    position INT NOT NULL DEFAULT 0,
    sync_permissions BOOLEAN NOT NULL DEFAULT TRUE,
    slowmode_seconds INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_channels_server_id (server_id),
    KEY idx_channels_server_category_position (server_id, category_id, position),
    CONSTRAINT fk_channels_server
        FOREIGN KEY (server_id) REFERENCES servers (id) ON DELETE CASCADE,
    CONSTRAINT fk_channels_category
        FOREIGN KEY (server_id, category_id)
        REFERENCES categories (server_id, id) ON DELETE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

CREATE TABLE permission_overwrites (
    id BIGINT NOT NULL,
    target_type ENUM('CATEGORY', 'CHANNEL') NOT NULL,
    target_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    allow_mask BIGINT NOT NULL DEFAULT 0,
    deny_mask BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_permission_overwrites_target_role (target_type, target_id, role_id),
    KEY idx_permission_overwrites_role_id (role_id),
    CONSTRAINT fk_permission_overwrites_role
        FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;
