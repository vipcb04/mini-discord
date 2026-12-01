package com.collab.workspace.application;

import com.collab.workspace.application.port.InviteRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.domain.invite.InviteCode;
import com.collab.workspace.domain.permission.PermissionBit;

import java.util.List;
import java.util.Objects;

public final class GetServerInvitesUseCase {
    private final ServerRepositoryPort servers;
    private final InviteRepositoryPort invites;
    private final ServerPermissionChecker permissions;

    public GetServerInvitesUseCase(
            ServerRepositoryPort servers,
            InviteRepositoryPort invites,
            ServerPermissionChecker permissions
    ) {
        this.servers = Objects.requireNonNull(servers);
        this.invites = Objects.requireNonNull(invites);
        this.permissions = Objects.requireNonNull(permissions);
    }

    public List<InviteCode> execute(Long userId, Long serverId) {
        if (servers.findById(serverId).isEmpty()) {
            throw new WorkspaceResourceNotFoundException("Server", serverId);
        }
        permissions.requireServerPermission(userId, serverId, PermissionBit.ADMIN);
        return invites.findByServerId(serverId);
    }
}
