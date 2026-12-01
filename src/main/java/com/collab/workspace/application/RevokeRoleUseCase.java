package com.collab.workspace.application;

import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.EventPublisherPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.event.ChannelRoleUpdatedEvent;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.server.ServerRole;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class RevokeRoleUseCase {
    private final RoleRepositoryPort roles;
    private final MemberRepositoryPort members;
    private final ServerPermissionChecker permissions;
    private final ChannelRepositoryPort channels;
    private final WorkspaceTransactionPort transactions;
    private final AuditLogService auditLog;
    private final EventPublisherPort events;

    public RevokeRoleUseCase(
            RoleRepositoryPort roles,
            MemberRepositoryPort members,
            ServerPermissionChecker permissions,
            ChannelRepositoryPort channels,
            WorkspaceTransactionPort transactions,
            AuditLogService auditLog,
            EventPublisherPort events
    ) {
        this.roles = Objects.requireNonNull(roles);
        this.members = Objects.requireNonNull(members);
        this.permissions = Objects.requireNonNull(permissions);
        this.channels = Objects.requireNonNull(channels);
        this.transactions = Objects.requireNonNull(transactions);
        this.auditLog = Objects.requireNonNull(auditLog);
        this.events = Objects.requireNonNull(events);
    }

    public void execute(Long actorId, Long serverId, Long memberId, Long roleId) {
        transactions.execute(() -> {
            permissions.requireServerPermission(actorId, serverId, PermissionBit.ADMIN);
            ServerRole role = roles.findById(roleId)
                    .filter(candidate -> candidate.serverId().equals(serverId))
                    .orElseThrow(() -> new WorkspaceResourceNotFoundException("Role", roleId));
            if (!members.existsMember(serverId, memberId)) {
                throw new WorkspaceResourceNotFoundException("Member", memberId);
            }
            members.revokeRole(serverId, memberId, role.id());
            auditLog.record(serverId, actorId, "ROLE_REVOKED", memberId, Map.of("roleId", role.id()));
            channels.findByServerId(serverId).forEach(channel ->
                    events.publish(new ChannelRoleUpdatedEvent(serverId, channel.id(), Set.of(role.id())))
            );
            return null;
        });
    }
}
