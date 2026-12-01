package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.domain.audit.AuditEntry;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "server_audit_log", catalog = "workspace_iam")
public class AuditLogJpaEntity {
    @Id
    private Long id;

    @Column(name = "server_id", nullable = false)
    private Long serverId;

    @Column(name = "actor_id", nullable = false)
    private Long actorId;

    @Column(nullable = false, length = 100)
    private String action;

    @Column(name = "target_id")
    private Long targetId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private Map<String, Object> details;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AuditLogJpaEntity() {
    }

    public AuditLogJpaEntity(AuditEntry entry) {
        id = entry.id();
        serverId = entry.serverId();
        actorId = entry.actorId();
        action = entry.action();
        targetId = entry.targetId();
        details = entry.details();
        createdAt = entry.createdAt();
    }

    public AuditEntry toDomain() {
        return new AuditEntry(id, serverId, actorId, action, targetId, details, createdAt);
    }
}
