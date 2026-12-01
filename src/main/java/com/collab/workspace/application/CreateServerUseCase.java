package com.collab.workspace.application;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.permission.DefaultRole;
import com.collab.workspace.domain.server.Server;
import com.collab.workspace.domain.server.ServerRole;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class CreateServerUseCase {
    private final ServerRepositoryPort servers;
    private final RoleRepositoryPort roles;
    private final MemberRepositoryPort members;
    private final WorkspaceTransactionPort transactions;
    private final SnowflakeIdGenerator ids;

    public CreateServerUseCase(
            ServerRepositoryPort servers,
            RoleRepositoryPort roles,
            MemberRepositoryPort members,
            WorkspaceTransactionPort transactions,
            SnowflakeIdGenerator ids
    ) {
        this.servers = Objects.requireNonNull(servers);
        this.roles = Objects.requireNonNull(roles);
        this.members = Objects.requireNonNull(members);
        this.transactions = Objects.requireNonNull(transactions);
        this.ids = Objects.requireNonNull(ids);
    }

    public Server execute(Long ownerId, String name) {
        return transactions.execute(() -> {
            Server server = servers.save(new Server(ids.nextId(), name, ownerId, Instant.now()));
            List<ServerRole> defaultRoles = Arrays.stream(DefaultRole.values())
                    .map(defaultRole -> new ServerRole(
                            ids.nextId(),
                            server.id(),
                            defaultRole.name(),
                            defaultRole.baseMask(),
                            true
                    ))
                    .toList();
            List<ServerRole> savedRoles = roles.saveAll(defaultRoles);
            members.addMember(server.id(), ownerId, Instant.now());
            ServerRole adminRole = savedRoles.stream()
                    .filter(role -> role.name().equals(DefaultRole.ADMIN.name()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Default ADMIN role was not persisted"));
            members.assignRole(server.id(), ownerId, adminRole.id());
            return server;
        });
    }
}
