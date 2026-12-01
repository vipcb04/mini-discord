package com.collab.workspace.infrastructure;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.DemoPermissionBenchmarkUseCase;
import com.collab.workspace.application.PermissionQueryPort;
import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.MemberRolePermission;
import com.collab.workspace.application.port.PermissionCacheMetricsPort;
import com.collab.workspace.application.port.PasswordHasherPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.server.Server;
import com.collab.workspace.domain.server.ServerRole;
import com.collab.workspace.domain.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

class DemoDataSeederTest {

    @Test
    @DisplayName("Seeding nhiều lần vẫn giữ đúng ba user, một server, role, category và channel")
    void seedingIsIdempotentAndBuildsTheExpectedWorkspace() {
        FakeWorkspace workspace = new FakeWorkspace();
        DemoDataSeeder seeder = new DemoDataSeeder(
                workspace.users,
                workspace.servers,
                workspace.roles,
                workspace.members,
                workspace.categories,
                workspace.channels,
                new PasswordHasherPort() {
                    @Override
                    public String hash(String rawPassword) {
                        return "hashed:" + rawPassword;
                    }

                    @Override
                    public boolean matches(String rawPassword, String passwordHash) {
                        return passwordHash.equals(hash(rawPassword));
                    }
                },
                new SnowflakeIdGenerator(1),
                new DirectTransaction()
        );

        seeder.run();
        seeder.run();

        assertThat(workspace.users.all()).hasSize(3)
                .extracting(User::email)
                .containsExactlyInAnyOrder("tv1@demo.com", "tv2@demo.com", "tv3@demo.com");
        assertThat(workspace.users.all()).allSatisfy(user -> assertThat(user.passwordHash()).isEqualTo("hashed:demo"));
        assertThat(workspace.servers.all()).singleElement().satisfies(server -> {
            assertThat(server.name()).isEqualTo("Demo");
            assertThat(server.ownerId()).isEqualTo(workspace.users.findByEmail("tv1@demo.com").orElseThrow().id());
        });
        assertThat(workspace.roles.all()).hasSize(3)
                .extracting(ServerRole::name)
                .containsExactlyInAnyOrder("ADMIN", "MOD", "MEMBER");
        assertThat(workspace.members.members).hasSize(3);
        assertThat(workspace.members.roleAssignments).hasSize(3);
        Long serverId = workspace.servers.all().get(0).id();
        Long adminRoleId = workspace.roles.all().stream()
                .filter(role -> role.name().equals("ADMIN"))
                .findFirst()
                .orElseThrow()
                .id();
        Long memberRoleId = workspace.roles.all().stream()
                .filter(role -> role.name().equals("MEMBER"))
                .findFirst()
                .orElseThrow()
                .id();
        assertThat(workspace.members.roleAssignments)
                .contains(serverId + ":" + workspace.users.findByEmail("tv1@demo.com").orElseThrow().id()
                        + ":" + adminRoleId)
                .contains(serverId + ":" + workspace.users.findByEmail("tv2@demo.com").orElseThrow().id()
                        + ":" + memberRoleId)
                .contains(serverId + ":" + workspace.users.findByEmail("tv3@demo.com").orElseThrow().id()
                        + ":" + memberRoleId);
        assertThat(workspace.categories.all()).hasSize(2);
        assertThat(workspace.channels.all()).hasSize(4);

        CategoryData staff = workspace.categories.all().stream()
                .filter(category -> category.name().equals("Staff"))
                .findFirst()
                .orElseThrow();
        assertThat(staff.overwrite().deny()).isEqualTo(PermissionBit.VIEW_CHANNEL.mask());
        assertThat(workspace.channels.all()).filteredOn(channel -> channel.categoryId().equals(staff.id()))
                .hasSize(2);
        assertThat(workspace.channels.all()).filteredOn(channel -> channel.name().equals("announcements"))
                .singleElement()
                .satisfies(channel -> {
                    assertThat(channel.type()).isEqualTo(ChannelType.ANNOUNCEMENT);
                    assertThat(channel.syncPermissions()).isFalse();
                });
        assertThat(workspace.channels.all()).extracting(ChannelData::name)
                .contains("dev-updates");
    }

    @Test
    @DisplayName("Benchmark gọi permission port 1000 lần và tính hit ratio")
    void benchmarkUsesOneThousandPermissionChecksAndReportsCacheRatio() {
        FakeWorkspace workspace = new FakeWorkspace();
        User owner = workspace.users.save(new User(1L, "tv1@demo.com", "hash", "TV1", null));
        User member = workspace.users.save(new User(2L, "tv2@demo.com", "hash", "TV2", null));
        Server server = workspace.servers.save(new Server(3L, "Demo", owner.id(), Instant.EPOCH));
        workspace.channels.save(new ChannelData(
                4L,
                server.id(),
                null,
                "general",
                ChannelType.TEXT,
                0,
                true,
                0,
                PermissionOverwrite.EMPTY
        ));
        FakeCacheMetrics metrics = new FakeCacheMetrics();
        AtomicInteger checks = new AtomicInteger();
        PermissionQueryPort permissions = (userId, channelId, permission) -> {
            if (checks.getAndIncrement() == 0) {
                metrics.misses++;
            } else {
                metrics.hits++;
            }
            return true;
        };
        DemoPermissionBenchmarkUseCase benchmark = new DemoPermissionBenchmarkUseCase(
                workspace.users,
                workspace.servers,
                workspace.channels,
                permissions,
                metrics
        );

        DemoPermissionBenchmarkUseCase.BenchmarkResult result = benchmark.execute();

        assertThat(checks).hasValue(1_000);
        assertThat(result.iterations()).isEqualTo(1_000);
        assertThat(result.averageMicros()).isGreaterThanOrEqualTo(0.0);
        assertThat(result.p95Micros()).isGreaterThanOrEqualTo(0.0);
        assertThat(result.cacheHitRatio()).isEqualTo(0.999);
    }

    private static final class FakeWorkspace {
        private final FakeUsers users = new FakeUsers();
        private final FakeServers servers = new FakeServers();
        private final FakeRoles roles = new FakeRoles();
        private final FakeMembers members = new FakeMembers();
        private final FakeCategories categories = new FakeCategories();
        private final FakeChannels channels = new FakeChannels();
    }

    private static final class FakeUsers implements UserRepositoryPort {
        private final Map<Long, User> values = new HashMap<>();

        @Override
        public Optional<User> findByEmail(String email) {
            return values.values().stream().filter(user -> user.email().equals(email)).findFirst();
        }

        @Override
        public Optional<User> findById(Long id) {
            return Optional.ofNullable(values.get(id));
        }

        @Override
        public User save(User user) {
            values.put(user.id(), user);
            return user;
        }

        private List<User> all() {
            return List.copyOf(values.values());
        }
    }

    private static final class FakeServers implements ServerRepositoryPort {
        private final Map<Long, Server> values = new HashMap<>();

        @Override
        public Server save(Server server) {
            values.put(server.id(), server);
            return server;
        }

        @Override
        public Optional<Server> findById(Long serverId) {
            return Optional.ofNullable(values.get(serverId));
        }

        @Override
        public Optional<Server> findByOwnerIdAndName(Long ownerId, String name) {
            return values.values().stream()
                    .filter(server -> server.ownerId().equals(ownerId) && server.name().equals(name))
                    .findFirst();
        }

        @Override
        public List<Server> findByMemberId(Long userId) {
            return List.copyOf(values.values());
        }

        private List<Server> all() {
            return List.copyOf(values.values());
        }
    }

    private static final class FakeRoles implements RoleRepositoryPort {
        private final Map<Long, ServerRole> values = new HashMap<>();

        @Override
        public List<ServerRole> saveAll(List<ServerRole> roles) {
            roles.forEach(role -> values.put(role.id(), role));
            return roles;
        }

        @Override
        public Optional<ServerRole> findById(Long roleId) {
            return Optional.ofNullable(values.get(roleId));
        }

        @Override
        public List<ServerRole> findByServerId(Long serverId) {
            return values.values().stream().filter(role -> role.serverId().equals(serverId)).toList();
        }

        private List<ServerRole> all() {
            return List.copyOf(values.values());
        }
    }

    private static final class FakeMembers implements MemberRepositoryPort {
        private final Set<String> members = new HashSet<>();
        private final Set<String> roleAssignments = new HashSet<>();

        @Override
        public void addMember(Long serverId, Long userId, Instant joinedAt) {
            members.add(serverId + ":" + userId);
        }

        @Override
        public boolean existsMember(Long serverId, Long userId) {
            return members.contains(serverId + ":" + userId);
        }

        @Override
        public void assignRole(Long serverId, Long userId, Long roleId) {
            roleAssignments.add(serverId + ":" + userId + ":" + roleId);
        }

        @Override
        public void revokeRole(Long serverId, Long userId, Long roleId) {
            roleAssignments.remove(serverId + ":" + userId + ":" + roleId);
        }

        @Override
        public List<Long> findRoleMasks(Long serverId, Long userId) {
            return List.of();
        }

        @Override
        public List<MemberRolePermission> findRolePermissions(Long serverId, Long userId) {
            return List.of();
        }

        @Override
        public List<Long> findMemberIdsByRole(Long serverId, Long roleId) {
            return List.of();
        }
    }

    private static final class FakeCategories implements CategoryRepositoryPort {
        private final Map<Long, CategoryData> values = new HashMap<>();

        @Override
        public CategoryData save(CategoryData category) {
            values.put(category.id(), category);
            return category;
        }

        @Override
        public Optional<CategoryData> findById(Long categoryId) {
            return Optional.ofNullable(values.get(categoryId));
        }

        @Override
        public List<CategoryData> findByServerId(Long serverId) {
            return values.values().stream().filter(category -> category.serverId().equals(serverId)).toList();
        }

        private List<CategoryData> all() {
            return List.copyOf(values.values());
        }
    }

    private static final class FakeChannels implements ChannelRepositoryPort {
        private final Map<Long, ChannelData> values = new HashMap<>();

        @Override
        public ChannelData save(ChannelData channel) {
            values.put(channel.id(), channel);
            return channel;
        }

        @Override
        public Optional<ChannelData> findById(Long channelId) {
            return Optional.ofNullable(values.get(channelId));
        }

        @Override
        public List<ChannelData> findByServerId(Long serverId) {
            return values.values().stream().filter(channel -> channel.serverId().equals(serverId)).toList();
        }

        private List<ChannelData> all() {
            return List.copyOf(values.values());
        }
    }

    private static final class FakeCacheMetrics implements PermissionCacheMetricsPort {
        private long hits;
        private long misses;

        @Override
        public CacheSnapshot snapshot() {
            return new CacheSnapshot(hits, misses);
        }
    }

    private static final class DirectTransaction implements WorkspaceTransactionPort {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    }
}
