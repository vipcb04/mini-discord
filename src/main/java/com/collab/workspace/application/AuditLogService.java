package com.collab.workspace.application;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.AuditLogRepositoryPort;
import com.collab.workspace.domain.audit.AuditEntry;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public final class AuditLogService {
    private final AuditLogRepositoryPort auditLog;
    private final SnowflakeIdGenerator ids;
    private final Clock clock;

    public AuditLogService(AuditLogRepositoryPort auditLog, SnowflakeIdGenerator ids, Clock clock) {
        this.auditLog = Objects.requireNonNull(auditLog);
        this.ids = Objects.requireNonNull(ids);
        this.clock = Objects.requireNonNull(clock);
    }

    public AuditEntry record(
            Long serverId,
            Long actorId,
            String action,
            Long targetId,
            Map<String, Object> details
    ) {
        return record(serverId, actorId, action, targetId, details, clock.instant());
    }

    public AuditEntry record(
            Long serverId,
            Long actorId,
            String action,
            Long targetId,
            Map<String, Object> details,
            Instant createdAt
    ) {
        AuditEntry entry = new AuditEntry(
                ids.nextId(),
                serverId,
                actorId,
                action,
                targetId,
                details,
                createdAt
        );
        return auditLog.save(entry);
    }
}
