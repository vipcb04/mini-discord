package com.collab.workspace.application;

import com.collab.workspace.application.port.AuditLogRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.domain.audit.AuditEntry;
import com.collab.workspace.domain.permission.PermissionBit;

import java.util.List;
import java.util.Objects;

public final class GetServerAuditLogUseCase {
    private final ServerRepositoryPort servers;
    private final AuditLogRepositoryPort auditLog;
    private final ServerPermissionChecker permissions;

    public GetServerAuditLogUseCase(
            ServerRepositoryPort servers,
            AuditLogRepositoryPort auditLog,
            ServerPermissionChecker permissions
    ) {
        this.servers = Objects.requireNonNull(servers);
        this.auditLog = Objects.requireNonNull(auditLog);
        this.permissions = Objects.requireNonNull(permissions);
    }

    public AuditLogPage execute(Long userId, Long serverId, Long beforeId, int limit) {
        if (limit < 1 || limit > 100 || (beforeId != null && beforeId <= 0)) {
            throw new InvalidAuditLogQueryException();
        }
        if (servers.findById(serverId).isEmpty()) {
            throw new WorkspaceResourceNotFoundException("Server", serverId);
        }
        permissions.requireServerPermission(userId, serverId, PermissionBit.ADMIN);

        List<AuditEntry> entries = auditLog.findBeforeId(serverId, beforeId, limit + 1);
        boolean hasNext = entries.size() > limit;
        List<AuditEntry> page = entries.stream().limit(limit).toList();
        Long nextCursor = hasNext ? page.get(page.size() - 1).id() : null;
        return new AuditLogPage(page, nextCursor);
    }

    public record AuditLogPage(List<AuditEntry> entries, Long nextCursor) {
        public AuditLogPage {
            entries = List.copyOf(entries);
        }
    }
}
