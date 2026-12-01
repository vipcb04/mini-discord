CREATE TABLE server_audit_log (
    id BIGINT NOT NULL,
    server_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    action VARCHAR(100) NOT NULL,
    target_id BIGINT NULL,
    details JSON NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_server_audit_log_server_id_id_desc (server_id, id DESC),
    KEY idx_server_audit_log_actor_id (actor_id),
    CONSTRAINT fk_server_audit_log_server
        FOREIGN KEY (server_id) REFERENCES servers (id) ON DELETE CASCADE,
    CONSTRAINT fk_server_audit_log_actor
        FOREIGN KEY (actor_id) REFERENCES users (id)
) ENGINE=InnoDB
  DEFAULT CHARACTER SET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;
