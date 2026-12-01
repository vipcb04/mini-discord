package com.collab.workspace.domain.audit;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public record AuditEntry(
        Long id,
        Long serverId,
        Long actorId,
        String action,
        Long targetId,
        Map<String, Object> details,
        Instant createdAt
) {
    public AuditEntry {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(serverId, "serverId must not be null");
        Objects.requireNonNull(actorId, "actorId must not be null");
        Objects.requireNonNull(action, "action must not be null");
        details = Map.copyOf(Objects.requireNonNull(details, "details must not be null"));
        Objects.requireNonNull(createdAt, "createdAt must not be null");
    }
}
