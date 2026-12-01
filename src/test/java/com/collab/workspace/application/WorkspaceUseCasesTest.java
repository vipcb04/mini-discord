package com.collab.workspace.application;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.MemberRolePermission;
import com.collab.workspace.application.port.RolePermissionOverwriteRepositoryPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelFactoryRegistry;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.DefaultRole;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.permission.PermissionOverwriteTarget;
import com.collab.workspace.domain.server.Server;
import com.collab.workspace.domain.server.ServerRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkspaceUseCasesTest {

    @Test
    @DisplayName("Tạo server lưu ba role mặc định và gán ADMIN cho owner")
    void createServerSeedsDefaultRolesAndAssignsOwnerAdmin() {
        FakeServers servers = new FakeServers();
        FakeRoles roles = new FakeRoles();
        FakeMembers members = new FakeMembers();
        CreateServerUseCase useCase = new CreateServerUseCase(
                servers,
                roles,
                members,
                new DirectTransaction(),
                new SnowflakeIdGenerator(1)
        );

        Server server = useCase.execute(55L, "Project");

        assertThat(server.ownerId()).isEqualTo(55L);
        assertThat(roles.saved).hasSize(3)
                .extracting(ServerRole::name)
                .containsExactlyInAnyOrder("ADMIN", "MOD", "MEMBER");
        assertThat(roles.saved)
                .filteredOn(ServerRole::isDefault)
                .extracting(ServerRole::permissions)
                .containsExactlyInAnyOrder(
                        DefaultRole.ADMIN.baseMask(),
                        DefaultRole.MOD.baseMask(),
                        DefaultRole.MEMBER.baseMask()
                );
        assertThat(members.members).containsExactly(server.id() + ":55");
        assertThat(members.assignedRoles).hasSize(1);
        assertThat(members.assignedRoles.get(0).roleId()).isEqualTo(
                roles.saved.stream().filter(role -> role.name().equals("ADMIN")).findFirst().orElseThrow().id()
        );
    }

    @Test
    @DisplayName("Member không thể tạo channel vì thiếu quyền ADMIN")
    void memberCannotCreateChannel() {
        FakeServers servers = new FakeServers();
        servers.save(new Server(100L, "Project", 10L, Instant.EPOCH));
        FakeMembers members = new FakeMembers();
        members.roleMasks = List.of(DefaultRole.MEMBER.baseMask());
        CreateChannelUseCase useCase = new CreateChannelUseCase(
                servers,
                new FakeCategories(),
                new FakeChannels(),
                new ServerPermissionChecker(members),
                new DirectTransaction(),
                ChannelFactoryRegistry.defaults(),
                new SnowflakeIdGenerator(1)
        );

        assertThatThrownBy(() -> useCase.execute(
                20L,
                100L,
                null,
                "general",
                ChannelType.TEXT,
                0,
                0
        )).isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    @DisplayName("GetServerTree dùng Composite để Member không thấy category bị khóa còn Admin thấy đủ")
    void serverTreeFiltersLockedCategoryAndItsChildren() {
        FakeServers servers = new FakeServers();
        servers.save(new Server(100L, "Project", 10L, Instant.EPOCH));
        FakeCategories categories = new FakeCategories();
        categories.save(new CategoryData(
                200L,
                100L,
                "Private",
                0,
                true,
                new PermissionOverwrite(0L, PermissionBit.VIEW_CHANNEL.mask())
        ));
        FakeChannels channels = new FakeChannels();
        channels.save(new ChannelData(
                300L, 100L, 200L, "general", ChannelType.TEXT,
                0, true, 0, PermissionOverwrite.EMPTY
        ));
        channels.save(new ChannelData(
                301L, 100L, 200L, "announcements", ChannelType.ANNOUNCEMENT,
                1, true, 0, new PermissionOverwrite(0L, PermissionBit.SEND_MESSAGE.mask())
        ));
        FakeMembers members = new FakeMembers();
        GetServerTreeUseCase useCase = new GetServerTreeUseCase(
                servers,
                categories,
                channels,
                (userId, channelId, permission) -> userId == 10L,
                ChannelFactoryRegistry.defaults(),
                new PermissionCalculator(),
                new RolePermissionOverwriteRepositoryPort() {
                    @Override
                    public Map<Long, PermissionOverwrite> findByTarget(
                            PermissionOverwriteTarget target,
                            Long targetId
                    ) {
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
        );
        ServerTree memberTree = useCase.execute(20L, 100L);
        ServerTree adminTree = useCase.execute(10L, 100L);

        assertThat(memberTree.nodes()).isEmpty();
        assertThat(adminTree.nodes()).hasSize(1);
        assertThat(adminTree.nodes().get(0).children()).hasSize(2);
    }

    private static final class DirectTransaction implements WorkspaceTransactionPort {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    }

    private static final class FakeServers implements ServerRepositoryPort {
        private final Map<Long, Server> saved = new HashMap<>();

        @Override
        public Server save(Server server) {
            saved.put(server.id(), server);
            return server;
        }

        @Override
        public Optional<Server> findById(Long serverId) {
            return Optional.ofNullable(saved.get(serverId));
        }

        @Override
        public Optional<Server> findByOwnerIdAndName(Long ownerId, String name) {
            return saved.values().stream()
                    .filter(server -> server.ownerId().equals(ownerId) && server.name().equals(name))
                    .findFirst();
        }

        @Override
        public List<Server> findByMemberId(Long userId) {
            return List.copyOf(saved.values());
        }
    }

    private static final class FakeRoles implements RoleRepositoryPort {
        private final List<ServerRole> saved = new ArrayList<>();

        @Override
        public List<ServerRole> saveAll(List<ServerRole> roles) {
            saved.addAll(roles);
            return roles;
        }

        @Override
        public Optional<ServerRole> findById(Long roleId) {
            return saved.stream().filter(role -> role.id().equals(roleId)).findFirst();
        }

        @Override
        public List<ServerRole> findByServerId(Long serverId) {
            return saved.stream().filter(role -> role.serverId().equals(serverId)).toList();
        }
    }

    private static final class FakeMembers implements MemberRepositoryPort {
        private final List<String> members = new ArrayList<>();
        private final List<RoleAssignment> assignedRoles = new ArrayList<>();
        private List<Long> roleMasks = List.of();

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
            assignedRoles.add(new RoleAssignment(serverId, userId, roleId));
        }

        @Override
        public void revokeRole(Long serverId, Long userId, Long roleId) {
            assignedRoles.remove(new RoleAssignment(serverId, userId, roleId));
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

    private record RoleAssignment(Long serverId, Long userId, Long roleId) {
    }

    private static final class FakeCategories implements CategoryRepositoryPort {
        private final Map<Long, CategoryData> saved = new HashMap<>();

        @Override
        public CategoryData save(CategoryData category) {
            saved.put(category.id(), category);
            return category;
        }

        @Override
        public Optional<CategoryData> findById(Long categoryId) {
            return Optional.ofNullable(saved.get(categoryId));
        }

        @Override
        public List<CategoryData> findByServerId(Long serverId) {
            return saved.values().stream().filter(category -> category.serverId().equals(serverId)).toList();
        }
    }

    private static final class FakeChannels implements ChannelRepositoryPort {
        private final Map<Long, ChannelData> saved = new HashMap<>();

        @Override
        public ChannelData save(ChannelData channel) {
            saved.put(channel.id(), channel);
            return channel;
        }

        @Override
        public Optional<ChannelData> findById(Long channelId) {
            return Optional.ofNullable(saved.get(channelId));
        }

        @Override
        public List<ChannelData> findByServerId(Long serverId) {
            return saved.values().stream().filter(channel -> channel.serverId().equals(serverId)).toList();
        }
    }
}
