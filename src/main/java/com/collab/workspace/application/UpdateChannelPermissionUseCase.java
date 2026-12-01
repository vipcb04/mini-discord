package com.collab.workspace.application;

import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.EventPublisherPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.RolePermissionOverwriteRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.event.ChannelRoleUpdatedEvent;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.permission.PermissionOverwriteTarget;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class UpdateChannelPermissionUseCase {
    private final ChannelRepositoryPort channels;
    private final ServerRepositoryPort servers;
    private final ServerPermissionChecker permissions;
    private final WorkspaceTransactionPort transactions;
    private final RoleRepositoryPort roles;
    private final AuditLogService auditLog;
    private final EventPublisherPort events;
    private final RolePermissionOverwriteRepositoryPort roleOverwrites;

    public UpdateChannelPermissionUseCase(
            ChannelRepositoryPort channels,
            ServerRepositoryPort servers,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            RoleRepositoryPort roles,
            AuditLogService auditLog,
            EventPublisherPort events,
            RolePermissionOverwriteRepositoryPort roleOverwrites
    ) {
        this.channels = Objects.requireNonNull(channels);
        this.servers = Objects.requireNonNull(servers);
        this.permissions = Objects.requireNonNull(permissions);
        this.transactions = Objects.requireNonNull(transactions);
        this.roles = Objects.requireNonNull(roles);
        this.auditLog = Objects.requireNonNull(auditLog);
        this.events = Objects.requireNonNull(events);
        this.roleOverwrites = Objects.requireNonNull(roleOverwrites);
    }

    public ChannelData execute(
            Long userId,
            Long channelId,
            PermissionOverwrite overwrite,
            boolean syncPermissions
    ) {
        return execute(userId, channelId, overwrite, syncPermissions, Map.of());
    }

    public ChannelData execute(
            Long userId,
            Long channelId,
            PermissionOverwrite overwrite,
            boolean syncPermissions,
            Map<Long, PermissionOverwrite> rolePermissionOverwrites
    ) {
        Objects.requireNonNull(overwrite, "overwrite must not be null");
        Map<Long, PermissionOverwrite> safeRoleOverwrites = Map.copyOf(rolePermissionOverwrites);
        return transactions.execute(() -> {
            ChannelData channel = channels.findById(channelId)
                    .orElseThrow(() -> new WorkspaceResourceNotFoundException("Channel", channelId));
            if (servers.findById(channel.serverId()).isEmpty()) {
                throw new WorkspaceResourceNotFoundException("Server", channel.serverId());
            }
            permissions.requireServerPermission(userId, channel.serverId(), PermissionBit.ADMIN);
            Set<Long> serverRoleIds = roles.findByServerId(channel.serverId()).stream()
                    .map(role -> role.id())
                    .collect(Collectors.toUnmodifiableSet());
            if (!serverRoleIds.containsAll(safeRoleOverwrites.keySet())) {
                Long invalidRoleId = safeRoleOverwrites.keySet().stream()
                        .filter(roleId -> !serverRoleIds.contains(roleId))
                        .findFirst()
                        .orElseThrow();
                throw new WorkspaceResourceNotFoundException("Role", invalidRoleId);
            }
            ChannelData updated = channels.save(channel.withPermissions(overwrite, syncPermissions));
            roleOverwrites.replaceByTarget(
                    PermissionOverwriteTarget.CHANNEL,
                    channelId,
                    safeRoleOverwrites
            );
            boolean channelLocked = ((overwrite.deny() & PermissionBit.VIEW_CHANNEL.mask()) != 0L
                    && (overwrite.allow() & PermissionBit.VIEW_CHANNEL.mask()) == 0L)
                    || safeRoleOverwrites.values().stream()
                    .anyMatch(roleOverwrite ->
                            (roleOverwrite.deny() & PermissionBit.VIEW_CHANNEL.mask()) != 0L
                                    && (roleOverwrite.allow() & PermissionBit.VIEW_CHANNEL.mask()) == 0L);
            String action = channelLocked
                    ? "CHANNEL_LOCKED"
                    : "CHANNEL_PERMISSIONS_UPDATED";
            Map<Long, Map<String, Long>> auditOverwrites = safeRoleOverwrites.entrySet().stream()
                    .collect(Collectors.toUnmodifiableMap(
                            Map.Entry::getKey,
                            entry -> Map.of("allowMask", entry.getValue().allow(), "denyMask", entry.getValue().deny())
                    ));
            auditLog.record(
                    updated.serverId(),
                    userId,
                    action,
                    updated.id(),
                    Map.of(
                            "allowMask", overwrite.allow(),
                            "denyMask", overwrite.deny(),
                            "syncPermissions", syncPermissions,
                            "roleOverwrites", auditOverwrites
                    )
            );
            Set<Long> affectedRoles = roles.findByServerId(updated.serverId()).stream()
                    .map(role -> role.id())
                    .collect(Collectors.toUnmodifiableSet());
            events.publish(new ChannelRoleUpdatedEvent(updated.serverId(), updated.id(), affectedRoles));
            return updated;
        });
    }
}
