package com.collab.workspace.api;

import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.application.GetServerAuditLogUseCase;
import com.collab.workspace.domain.audit.AuditEntry;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@Validated
@RequestMapping("/api/servers/{serverId}/audit-log")
public class AuditLogController {
    private final GetServerAuditLogUseCase getAuditLog;

    public AuditLogController(GetServerAuditLogUseCase getAuditLog) {
        this.getAuditLog = getAuditLog;
    }

    @GetMapping
    public AuditLogResponse get(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit
    ) {
        GetServerAuditLogUseCase.AuditLogPage page =
                getAuditLog.execute(currentUser.userId(), serverId, cursor, limit);
        return new AuditLogResponse(
                page.entries().stream().map(AuditEntryResponse::from).toList(),
                page.nextCursor()
        );
    }

    public record AuditLogResponse(List<AuditEntryResponse> entries, Long nextCursor) {
    }

    public record AuditEntryResponse(
            Long id,
            Long serverId,
            Long actorId,
            String action,
            Long targetId,
            Map<String, Object> details,
            Instant createdAt
    ) {
        private static AuditEntryResponse from(AuditEntry entry) {
            return new AuditEntryResponse(
                    entry.id(),
                    entry.serverId(),
                    entry.actorId(),
                    entry.action(),
                    entry.targetId(),
                    entry.details(),
                    entry.createdAt()
            );
        }
    }
}
