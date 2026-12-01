package com.collab.workspace.application.port;

import com.collab.workspace.domain.audit.AuditEntry;

import java.util.List;

public interface AuditLogRepositoryPort {
    AuditEntry save(AuditEntry entry);

    List<AuditEntry> findBeforeId(Long serverId, Long beforeId, int limit);
}
