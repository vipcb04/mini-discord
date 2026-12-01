package com.collab.workspace.application;

import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.domain.server.ServerRole;

import java.util.List;
import java.util.Objects;

public final class GetServerRolesUseCase {
    private final ServerRepositoryPort servers;
    private final MemberRepositoryPort members;
    private final RoleRepositoryPort roles;

    public GetServerRolesUseCase(
            ServerRepositoryPort servers,
            MemberRepositoryPort members,
            RoleRepositoryPort roles
    ) {
        this.servers = Objects.requireNonNull(servers);
        this.members = Objects.requireNonNull(members);
        this.roles = Objects.requireNonNull(roles);
    }

    public List<ServerRole> execute(Long userId, Long serverId) {
        if (servers.findById(serverId).isEmpty()) {
            throw new WorkspaceResourceNotFoundException("Server", serverId);
        }
        if (!members.existsMember(serverId, userId)) {
            throw new ForbiddenOperationException();
        }
        return roles.findByServerId(serverId);
    }
}
