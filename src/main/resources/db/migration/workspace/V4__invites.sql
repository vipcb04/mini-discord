CREATE TABLE invites (
    code CHAR(6) NOT NULL,
    server_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    expires_at DATETIME(6) NULL,
    max_uses INT NULL,
    used_count INT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (code),
    KEY idx_invites_server_id (server_id),
    KEY idx_invites_created_by (created_by),
    CONSTRAINT fk_invites_server
        FOREIGN KEY (server_id) REFERENCES servers (id) ON DELETE CASCADE,
    CONSTRAINT fk_invites_created_by
        FOREIGN KEY (created_by) REFERENCES users (id)
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;
