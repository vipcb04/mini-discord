package com.collab.workspace.application;

import com.collab.workspace.application.port.InviteRepositoryPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.invite.InviteCode;
import com.collab.workspace.domain.permission.DefaultRole;
import com.collab.workspace.domain.server.ServerRole;

import java.time.Clock;
import java.util.Objects;

public final class JoinServerByInviteUseCase {
    private final InviteRepositoryPort invites;
    private final MemberRepositoryPort members;
    private final RoleRepositoryPort roles;
    private final WorkspaceTransactionPort transactions;
    private final Clock clock;

    public JoinServerByInviteUseCase(
            InviteRepositoryPort invites,
            MemberRepositoryPort members,
            RoleRepositoryPort roles,
            WorkspaceTransactionPort transactions,
            Clock clock
    ) {
        this.invites = Objects.requireNonNull(invites);
        this.members = Objects.requireNonNull(members);
        this.roles = Objects.requireNonNull(roles);
        this.transactions = Objects.requireNonNull(transactions);
        this.clock = Objects.requireNonNull(clock);
    }

    public JoinResult execute(Long userId, String code) {
        return transactions.execute(() -> {
            InviteCode invite = invites.findByCode(code)
                    .orElseThrow(() -> new InviteNotFoundException(code));
            if (members.existsMember(invite.serverId(), userId)) {
                throw new AlreadyServerMemberException();
            }

            invite.consume(clock.instant());
            ServerRole memberRole = roles.findByServerId(invite.serverId()).stream()
                    .filter(role -> role.name().equals(DefaultRole.MEMBER.name()))
                    .findFirst()
                    .orElseThrow(() -> new WorkspaceResourceNotFoundException("Default MEMBER role", invite.serverId()));
            invites.save(invite);
            members.addMember(invite.serverId(), userId, clock.instant());
            members.assignRole(invite.serverId(), userId, memberRole.id());
            return new JoinResult(invite.serverId(), userId);
        });
    }

    public record JoinResult(Long serverId, Long userId) {
    }
}
