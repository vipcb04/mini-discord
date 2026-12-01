package com.collab.workspace.application;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.shared.kernel.DomainEvent;
import com.collab.workspace.application.port.AuditLogRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.EventPublisherPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.MemberRolePermission;
import com.collab.workspace.application.port.RolePermissionOverwriteRepositoryPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.audit.AuditEntry;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.event.ChannelRoleUpdatedEvent;
import com.collab.workspace.domain.permission.DefaultRole;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.permission.PermissionOverwriteTarget;
import com.collab.workspace.domain.server.Server;
import com.collab.workspace.domain.server.ServerRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

class WorkspaceAuditWorkflowTest {
    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    @DisplayName("Khóa kênh lưu DB, ghi đúng audit action rồi phát một sự kiện")
    void channelLockPersistsAuditsAndPublishesOnceInOrder() {
        List<String> operations = new ArrayList<>();
        FakeChannels channels = new FakeChannels(operations);
        FakeAuditLog auditEntries = new FakeAuditLog(operations);
        List<DomainEvent> publishedEvents = new ArrayList<>();
        EventPublisherPort events = event -> {
            operations.add("event");
            publishedEvents.add(event);
        };
        UpdateChannelPermissionUseCase useCase = new UpdateChannelPermissionUseCase(
                channels,
                serverRepository(),
                new ServerPermissionChecker(new FakeMembers(List.of(DefaultRole.ADMIN.baseMask()))),
                new DirectTransaction(),
                new FakeRoles(),
                new AuditLogService(auditEntries, new SnowflakeIdGenerator(1), CLOCK),
                events,
                new EmptyRoleOverwrites()
        );

        ChannelData result = useCase.execute(
                7L,
                30L,
                new PermissionOverwrite(0L, PermissionBit.VIEW_CHANNEL.mask()),
                false
        );

        assertThat(result.overwrite().deny()).isEqualTo(PermissionBit.VIEW_CHANNEL.mask());
        assertThat(operations).containsExactly("db", "audit", "event");
        assertThat(auditEntries.entries).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.action()).isEqualTo("CHANNEL_LOCKED");
                    assertThat(entry.serverId()).isEqualTo(2L);
                    assertThat(entry.actorId()).isEqualTo(7L);
                    assertThat(entry.targetId()).isEqualTo(30L);
                });
        assertThat(publishedEvents).containsExactly(new ChannelRoleUpdatedEvent(2L, 30L, Set.of(40L, 41L)));
    }

    @Test
    @DisplayName("Gán role ghi audit đúng action và phát sự kiện cho các kênh của server")
    void assigningRoleAuditsAndPublishesAffectedRoleForChannels() {
        List<String> operations = new ArrayList<>();
        FakeAuditLog auditEntries = new FakeAuditLog(operations);
        List<DomainEvent> publishedEvents = new ArrayList<>();
        FakeChannels channels = new FakeChannels(operations);
        FakeMembers members = new FakeMembers(List.of(DefaultRole.ADMIN.baseMask()));
        AssignRoleUseCase useCase = new AssignRoleUseCase(
                new FakeRoles(),
                members,
                new ServerPermissionChecker(members),
                channels,
                new DirectTransaction(),
                new AuditLogService(auditEntries, new SnowflakeIdGenerator(1), CLOCK),
                event -> publishedEvents.add(event)
        );

        useCase.execute(7L, 2L, 8L, 40L);

        assertThat(auditEntries.entries).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.action()).isEqualTo("ROLE_ASSIGNED");
                    assertThat(entry.targetId()).isEqualTo(8L);
                    assertThat(entry.details()).containsEntry("roleId", 40L);
                });
        assertThat(publishedEvents).containsExactly(new ChannelRoleUpdatedEvent(2L, 30L, Set.of(40L)));
    }

    private static ServerRepositoryPort serverRepository() {
        return new ServerRepositoryPort() {
            @Override
            public Server save(Server server) {
                return server;
            }

            @Override
            public Optional<Server> findById(Long serverId) {
                return Optional.of(new Server(2L, "server", 7L, NOW));
            }

            @Override
            public Optional<Server> findByOwnerIdAndName(Long ownerId, String name) {
                return Optional.empty();
            }

            @Override
            public List<Server> findByMemberId(Long userId) {
                return List.of();
            }
        };
    }

    private static final class DirectTransaction implements WorkspaceTransactionPort {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    }

    private static final class FakeChannels implements ChannelRepositoryPort {
        private final List<String> operations;
        private ChannelData channel = channel();

        private FakeChannels(List<String> operations) {
            this.operations = operations;
        }

        @Override
        public ChannelData save(ChannelData updated) {
            operations.add("db");
            channel = updated;
            return updated;
        }

        @Override
        public Optional<ChannelData> findById(Long channelId) {
            return channel.id().equals(channelId) ? Optional.of(channel) : Optional.empty();
        }

        @Override
        public List<ChannelData> findByServerId(Long serverId) {
            return List.of(channel);
        }

        private static ChannelData channel() {
            return new ChannelData(30L, 2L, null, "general", ChannelType.TEXT, 0, true, 0,
                    PermissionOverwrite.EMPTY);
        }
    }

    private static final class FakeMembers implements MemberRepositoryPort {
        private final List<Long> masks;

        private FakeMembers(List<Long> masks) {
            this.masks = masks;
        }

        @Override
        public void addMember(Long serverId, Long userId, Instant joinedAt) {
        }

        @Override
        public boolean existsMember(Long serverId, Long userId) {
            return true;
        }

        @Override
        public void assignRole(Long serverId, Long userId, Long roleId) {
        }

        @Override
        public void revokeRole(Long serverId, Long userId, Long roleId) {
        }

        @Override
        public List<Long> findRoleMasks(Long serverId, Long userId) {
            return masks;
        }

        @Override
        public List<MemberRolePermission> findRolePermissions(Long serverId, Long userId) {
            return masks.stream().map(mask -> new MemberRolePermission(-1L, mask)).toList();
        }

        @Override
        public List<Long> findMemberIdsByRole(Long serverId, Long roleId) {
            return List.of();
        }
    }

    private static final class FakeRoles implements RoleRepositoryPort {
        @Override
        public List<ServerRole> saveAll(List<ServerRole> roles) {
            return roles;
        }

        @Override
        public Optional<ServerRole> findById(Long roleId) {
            return Optional.of(new ServerRole(40L, 2L, "MEMBER", DefaultRole.MEMBER.baseMask(), true));
        }

        @Override
        public List<ServerRole> findByServerId(Long serverId) {
            return List.of(
                    new ServerRole(40L, serverId, "MEMBER", DefaultRole.MEMBER.baseMask(), true),
                    new ServerRole(41L, serverId, "MOD", DefaultRole.MOD.baseMask(), false)
            );
        }
    }

    private static final class FakeAuditLog implements AuditLogRepositoryPort {
        private final List<AuditEntry> entries = new ArrayList<>();
        private final List<String> operations;

        private FakeAuditLog(List<String> operations) {
            this.operations = operations;
        }

        @Override
        public AuditEntry save(AuditEntry entry) {
            operations.add("audit");
            entries.add(entry);
            return entry;
        }

        @Override
        public List<AuditEntry> findBeforeId(Long serverId, Long beforeId, int limit) {
            return List.of();
        }

    }

    private static final class EmptyRoleOverwrites implements RolePermissionOverwriteRepositoryPort {
        @Override
        public Map<Long, PermissionOverwrite> findByTarget(PermissionOverwriteTarget target, Long targetId) {
            return Map.of();
        }

        @Override
        public void replaceByTarget(
                PermissionOverwriteTarget target,
                Long targetId,
                Map<Long, PermissionOverwrite> overwrites
        ) {
        }
    }
}
