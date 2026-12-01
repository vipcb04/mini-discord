package com.collab.workspace.application;

import com.collab.workspace.application.port.InviteRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.invite.CodeGenerator;
import com.collab.workspace.domain.invite.InviteCode;
import com.collab.workspace.domain.invite.InviteCodeBuilder;
import com.collab.workspace.domain.invite.InviteCodeDirector;
import com.collab.workspace.domain.permission.PermissionBit;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public final class CreateInviteUseCase {
    private final ServerRepositoryPort servers;
    private final InviteRepositoryPort invites;
    private final ServerPermissionChecker permissions;
    private final WorkspaceTransactionPort transactions;
    private final CodeGenerator codeGenerator;
    private final Clock clock;
    private final AuditLogService auditLog;

    public CreateInviteUseCase(
            ServerRepositoryPort servers,
            InviteRepositoryPort invites,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            CodeGenerator codeGenerator,
            Clock clock,
            AuditLogService auditLog
    ) {
        this.servers = Objects.requireNonNull(servers);
        this.invites = Objects.requireNonNull(invites);
        this.permissions = Objects.requireNonNull(permissions);
        this.transactions = Objects.requireNonNull(transactions);
        this.codeGenerator = Objects.requireNonNull(codeGenerator);
        this.clock = Objects.requireNonNull(clock);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    public InviteCode execute(Long creatorId, Long serverId, Instant expiresAt, Integer maxUses) {
        return transactions.execute(() -> {
            if (servers.findById(serverId).isEmpty()) {
                throw new WorkspaceResourceNotFoundException("Server", serverId);
            }
            permissions.requireServerPermission(creatorId, serverId, PermissionBit.ADMIN);

            InviteCodeDirector director = new InviteCodeDirector(codeGenerator, clock);
            InviteCodeBuilder builder = expiresAt == null && maxUses == null
                    ? director.oneDayTenUses()
                    : director.permanent();
            builder.forServer(serverId).createdBy(creatorId);
            if (expiresAt != null) {
                builder.expiresAt(expiresAt);
            }
            if (maxUses != null) {
                builder.maxUses(maxUses);
            }
            InviteCode invite = invites.save(builder.build());
            auditLog.record(
                    serverId,
                    creatorId,
                    "INVITE_CREATED",
                    null,
                    Map.of(
                            "code", invite.code(),
                            "expiresAt", invite.expiresAt() == null ? "permanent" : invite.expiresAt().toString(),
                            "maxUses", invite.maxUses() == null ? "unlimited" : invite.maxUses()
                    )
            );
            return invite;
        });
    }
}
