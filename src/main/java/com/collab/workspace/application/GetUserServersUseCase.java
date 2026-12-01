package com.collab.workspace.application;

import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.port.MemberRolePermission;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.domain.server.Server;

import java.util.List;
import java.util.Objects;

public final class GetUserServersUseCase {
    private final ServerRepositoryPort servers;
    private final MemberRepositoryPort members;

    public GetUserServersUseCase(ServerRepositoryPort servers, MemberRepositoryPort members) {
        this.servers = Objects.requireNonNull(servers);
        this.members = Objects.requireNonNull(members);
    }

    public List<ServerMembership> execute(Long userId) {
        return servers.findByMemberId(userId).stream()
                .map(server -> new ServerMembership(
                        server.id(),
                        server.name(),
                        server.ownerId(),
                        members.findRolePermissions(server.id(), userId).stream()
                                .map(MemberRolePermission::permissions)
                                .anyMatch(mask -> PermissionBit.hasPermission(mask, PermissionBit.ADMIN))
                ))
                .toList();
    }

    public record ServerMembership(Long id, String name, Long ownerId, boolean admin) {
    }
}
