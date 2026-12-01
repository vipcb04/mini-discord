package com.collab.workspace.application;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.AuditLogRepositoryPort;
import com.collab.workspace.application.port.InviteRepositoryPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.MemberRolePermission;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.invite.InviteCode;
import com.collab.workspace.domain.audit.AuditEntry;
import com.collab.workspace.domain.permission.DefaultRole;
import com.collab.workspace.domain.server.Server;
import com.collab.workspace.domain.server.ServerRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InviteUseCasesTest {
    private static final Instant NOW = Instant.parse("2026-11-30T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    @DisplayName("Admin tạo invite dùng preset Builder Director và lưu được mã duy nhất")
    void adminCreatesInviteWithDefaultDirectorPreset() {
        FakeServers servers = new FakeServers();
        servers.save(new Server(1L, "Workspace", 10L, NOW));
        FakeMembers members = new FakeMembers();
        members.roleMasks = List.of(DefaultRole.ADMIN.baseMask());
        FakeInvites invites = new FakeInvites();
        FakeAuditLog auditEntries = new FakeAuditLog();
        CreateInviteUseCase useCase = new CreateInviteUseCase(
                servers,
                invites,
                new ServerPermissionChecker(members),
                new DirectTransaction(),
                () -> "ABC234",
                CLOCK,
                new AuditLogService(auditEntries, new SnowflakeIdGenerator(1), CLOCK)
        );

        InviteCode invite = useCase.execute(10L, 1L, null, null);

        assertThat(invite.code()).isEqualTo("ABC234");
        assertThat(invite.serverId()).isEqualTo(1L);
        assertThat(invite.createdBy()).isEqualTo(10L);
        assertThat(invite.expiresAt()).isEqualTo(NOW.plusSeconds(86_400));
        assertThat(invite.maxUses()).isEqualTo(10);
        assertThat(auditEntries.entries).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.action()).isEqualTo("INVITE_CREATED");
                    assertThat(entry.actorId()).isEqualTo(10L);
                    assertThat(entry.details()).containsEntry("code", "ABC234");
                });
    }

    @Test
    @DisplayName("Member không được tạo invite")
    void memberCannotCreateInvite() {
        FakeServers servers = new FakeServers();
        servers.save(new Server(1L, "Workspace", 10L, NOW));
        FakeMembers members = new FakeMembers();
        members.roleMasks = List.of(DefaultRole.MEMBER.baseMask());
        FakeAuditLog auditEntries = new FakeAuditLog();
        CreateInviteUseCase useCase = new CreateInviteUseCase(
                servers,
                new FakeInvites(),
                new ServerPermissionChecker(members),
                new DirectTransaction(),
                () -> "ABC234",
                CLOCK,
                new AuditLogService(auditEntries, new SnowflakeIdGenerator(1), CLOCK)
        );

        assertThatThrownBy(() -> useCase.execute(20L, 1L, null, null))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    @DisplayName("Join invite consume mã và gán role MEMBER; thành viên hiện tại bị chặn")
    void joinConsumesInviteAndAssignsMemberRole() {
        FakeInvites invites = new FakeInvites();
        InviteCode invite = new InviteCode("ABC234", 1L, 10L, null, 2, 0, 0);
        invites.save(invite);
        FakeMembers members = new FakeMembers();
        FakeRoles roles = new FakeRoles();
        roles.roles = List.of(new ServerRole(90L, 1L, "MEMBER", DefaultRole.MEMBER.baseMask(), true));
        JoinServerByInviteUseCase useCase = joinUseCase(invites, members, roles);

        JoinServerByInviteUseCase.JoinResult joined = useCase.execute(20L, "ABC234");

        assertThat(joined.serverId()).isEqualTo(1L);
        assertThat(members.existsMember(1L, 20L)).isTrue();
        assertThat(members.assignments).containsExactly("1:20:90");
        assertThat(invites.findByCode("ABC234").orElseThrow().usedCount()).isEqualTo(1);
        assertThatThrownBy(() -> useCase.execute(20L, "ABC234"))
                .isInstanceOf(AlreadyServerMemberException.class);
        assertThat(invites.findByCode("ABC234").orElseThrow().usedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Hai lần join đồng thời với maxUses=1 chỉ cho một giao dịch thành công")
    void concurrentJoinConsumesSingleUseOnlyOnce() throws Exception {
        FakeInvites invites = new FakeInvites();
        invites.save(new InviteCode("ABC234", 1L, 10L, null, 1, 0, 0));
        invites.readBarrier = new CyclicBarrier(2);
        FakeMembers members = new FakeMembers();
        FakeRoles roles = new FakeRoles();
        roles.roles = List.of(new ServerRole(90L, 1L, "MEMBER", DefaultRole.MEMBER.baseMask(), true));
        JoinServerByInviteUseCase useCase = joinUseCase(invites, members, roles);

        var executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> tryJoin(useCase, 21L));
            var second = executor.submit(() -> tryJoin(useCase, 22L));

            assertThat(List.of(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        } finally {
            executor.shutdownNow();
        }

        invites.readBarrier = null;
        assertThat(invites.findByCode("ABC234").orElseThrow().usedCount()).isEqualTo(1);
        assertThat(members.memberKeys).hasSize(1);
    }

    private static boolean tryJoin(JoinServerByInviteUseCase useCase, Long userId) {
        try {
            useCase.execute(userId, "ABC234");
            return true;
        } catch (ObjectOptimisticLockingFailureException exception) {
            return false;
        }
    }

    private static JoinServerByInviteUseCase joinUseCase(
            FakeInvites invites,
            FakeMembers members,
            FakeRoles roles
    ) {
        return new JoinServerByInviteUseCase(
                invites,
                members,
                roles,
                new DirectTransaction(),
                CLOCK
        );
    }

    private static final class DirectTransaction implements WorkspaceTransactionPort {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    }

    private static final class FakeServers implements ServerRepositoryPort {
        private final Map<Long, Server> servers = new HashMap<>();

        @Override
        public Server save(Server server) {
            servers.put(server.id(), server);
            return server;
        }

        @Override
        public Optional<Server> findById(Long serverId) {
            return Optional.ofNullable(servers.get(serverId));
        }

        @Override
        public Optional<Server> findByOwnerIdAndName(Long ownerId, String name) {
            return servers.values().stream()
                    .filter(server -> server.ownerId().equals(ownerId) && server.name().equals(name))
                    .findFirst();
        }

        @Override
        public List<Server> findByMemberId(Long userId) {
            return List.copyOf(servers.values());
        }
    }

    private static final class FakeInvites implements InviteRepositoryPort {
        private final Map<String, InviteCode> invites = new HashMap<>();
        private final Object lock = new Object();
        private volatile CyclicBarrier readBarrier;

        @Override
        public InviteCode save(InviteCode invite) {
            synchronized (lock) {
                InviteCode current = invites.get(invite.code());
                if (current != null) {
                    if (current.version() != invite.version()) {
                        throw new ObjectOptimisticLockingFailureException(InviteCode.class, invite.code());
                    }
                    InviteCode updated = copy(invite, invite.version() + 1);
                    invites.put(updated.code(), updated);
                    return updated;
                }
                invites.put(invite.code(), copy(invite, invite.version()));
                return invite;
            }
        }

        @Override
        public Optional<InviteCode> findByCode(String code) {
            InviteCode snapshot;
            synchronized (lock) {
                snapshot = Optional.ofNullable(invites.get(code))
                        .map(invite -> copy(invite, invite.version()))
                        .orElse(null);
            }
            CyclicBarrier barrier = readBarrier;
            if (barrier != null) {
                try {
                    barrier.await(3, TimeUnit.SECONDS);
                } catch (Exception exception) {
                    throw new IllegalStateException("Concurrent invite reads did not synchronize", exception);
                }
            }
            return Optional.ofNullable(snapshot);
        }

        @Override
        public boolean existsByCode(String code) {
            return invites.containsKey(code);
        }

        @Override
        public List<InviteCode> findByServerId(Long serverId) {
            return invites.values().stream().filter(invite -> invite.serverId().equals(serverId)).toList();
        }

        private static InviteCode copy(InviteCode invite, long version) {
            return new InviteCode(
                    invite.code(),
                    invite.serverId(),
                    invite.createdBy(),
                    invite.expiresAt(),
                    invite.maxUses(),
                    invite.usedCount(),
                    version
            );
        }
    }

    private static final class FakeAuditLog implements AuditLogRepositoryPort {
        private final List<AuditEntry> entries = new ArrayList<>();

        @Override
        public AuditEntry save(AuditEntry entry) {
            entries.add(entry);
            return entry;
        }

        @Override
        public List<AuditEntry> findBeforeId(Long serverId, Long beforeId, int limit) {
            return List.of();
        }
    }

    private static final class FakeMembers implements MemberRepositoryPort {
        private final Set<String> memberKeys = new HashSet<>();
        private final List<String> assignments = new ArrayList<>();
        private List<Long> roleMasks = List.of();

        @Override
        public synchronized void addMember(Long serverId, Long userId, Instant joinedAt) {
            memberKeys.add(serverId + ":" + userId);
        }

        @Override
        public synchronized boolean existsMember(Long serverId, Long userId) {
            return memberKeys.contains(serverId + ":" + userId);
        }

        @Override
        public synchronized void assignRole(Long serverId, Long userId, Long roleId) {
            assignments.add(serverId + ":" + userId + ":" + roleId);
        }

        @Override
        public void revokeRole(Long serverId, Long userId, Long roleId) {
            assignments.remove(serverId + ":" + userId + ":" + roleId);
        }

        @Override
        public List<Long> findRoleMasks(Long serverId, Long userId) {
            return roleMasks;
        }

        @Override
        public List<MemberRolePermission> findRolePermissions(Long serverId, Long userId) {
            return roleMasks.stream().map(mask -> new MemberRolePermission(-1L, mask)).toList();
        }

        @Override
        public List<Long> findMemberIdsByRole(Long serverId, Long roleId) {
            return List.of();
        }
    }

    private static final class FakeRoles implements RoleRepositoryPort {
        private List<ServerRole> roles = List.of();

        @Override
        public List<ServerRole> saveAll(List<ServerRole> roles) {
            this.roles = roles;
            return roles;
        }

        @Override
        public Optional<ServerRole> findById(Long roleId) {
            return roles.stream().filter(role -> role.id().equals(roleId)).findFirst();
        }

        @Override
        public List<ServerRole> findByServerId(Long serverId) {
            return roles.stream().filter(role -> role.serverId().equals(serverId)).toList();
        }
    }
}
