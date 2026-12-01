package com.collab.workspace.infrastructure.permission;

import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.MemberRolePermission;
import com.collab.workspace.application.port.RolePermissionOverwriteRepositoryPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.ChannelFactoryRegistry;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.permission.PermissionOverwriteTarget;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DbPermissionEvaluatorTest {

    @Test
    @DisplayName("Kênh đồng bộ dùng overwrite danh mục; kênh không đồng bộ dùng overwrite riêng")
    void selectsCategoryOrChannelOverwriteFromSyncFlag() {
        PermissionOverwrite categoryOverwrite = new PermissionOverwrite(
                0L,
                PermissionBit.VIEW_CHANNEL.mask()
        );
        CategoryData category = new CategoryData(
                30L,
                40L,
                "private",
                0,
                true,
                categoryOverwrite
        );
        ChannelData syncedChannel = channel(50L, true);
        ChannelData independentChannel = channel(51L, false);
        DbPermissionEvaluator evaluator = evaluator(
                new FakeChannels(syncedChannel, independentChannel),
                new FakeCategories(category),
                new FakeMembers(PermissionBit.VIEW_CHANNEL.mask()),
                new EmptyRoleOverwrites()
        );

        assertThat(evaluator.hasPermission(10L, 50L, PermissionBit.VIEW_CHANNEL)).isFalse();
        assertThat(evaluator.hasPermission(10L, 51L, PermissionBit.VIEW_CHANNEL)).isTrue();
    }

    @Test
    @DisplayName("Channel overwrite theo role có thể deny quyền base của role")
    void roleSpecificChannelDenyOverridesRoleBase() {
        ChannelData channel = channel(60L, false);
        DbPermissionEvaluator evaluator = evaluator(
                new FakeChannels(channel),
                new FakeCategories(new CategoryData(
                        30L, 40L, "public", 0, true, PermissionOverwrite.EMPTY
                )),
                new FakeMembers(PermissionBit.VIEW_CHANNEL.mask()),
                new FakeRoleOverwrites(Map.of(60L, Map.of(
                        9L,
                        new PermissionOverwrite(0L, PermissionBit.VIEW_CHANNEL.mask())
                )))
        );

        assertThat(evaluator.hasPermission(10L, 60L, PermissionBit.VIEW_CHANNEL)).isFalse();
    }

    @Test
    @DisplayName("Announcement và ReadOnly chỉ cho Admin gửi qua permission evaluator")
    void channelTypesRestrictSendPermissionForNonAdmins() {
        for (ChannelType type : List.of(ChannelType.ANNOUNCEMENT, ChannelType.READ_ONLY)) {
            ChannelData channel = channel(70L, false, type);
            DbPermissionEvaluator memberEvaluator = evaluator(
                    new FakeChannels(channel),
                    publicCategory(),
                    new FakeMembers(PermissionBit.SEND_MESSAGE.mask()),
                    new EmptyRoleOverwrites()
            );
            DbPermissionEvaluator adminEvaluator = evaluator(
                    new FakeChannels(channel),
                    publicCategory(),
                    new FakeMembers(PermissionBit.ADMIN.mask()),
                    new EmptyRoleOverwrites()
            );

            assertThat(memberEvaluator.hasPermission(10L, 70L, PermissionBit.SEND_MESSAGE)).isFalse();
            assertThat(adminEvaluator.hasPermission(10L, 70L, PermissionBit.SEND_MESSAGE)).isTrue();
        }
    }

    @Test
    @DisplayName("Text channel giữ quyền gửi theo role")
    void textChannelKeepsRoleSendPermission() {
        DbPermissionEvaluator evaluator = evaluator(
                new FakeChannels(channel(80L, false, ChannelType.TEXT)),
                publicCategory(),
                new FakeMembers(PermissionBit.SEND_MESSAGE.mask()),
                new EmptyRoleOverwrites()
        );

        assertThat(evaluator.hasPermission(10L, 80L, PermissionBit.SEND_MESSAGE)).isTrue();
    }

    private static DbPermissionEvaluator evaluator(
            FakeChannels channels,
            FakeCategories categories,
            FakeMembers members,
            RolePermissionOverwriteRepositoryPort overwrites
    ) {
        return new DbPermissionEvaluator(
                channels,
                categories,
                members,
                overwrites,
                ChannelFactoryRegistry.defaults(),
                new PermissionCalculator()
        );
    }

    private static FakeCategories publicCategory() {
        return new FakeCategories(new CategoryData(
                30L, 40L, "public", 0, true, PermissionOverwrite.EMPTY
        ));
    }

    private static ChannelData channel(Long id, boolean syncPermissions) {
        return channel(id, syncPermissions, ChannelType.TEXT);
    }

    private static ChannelData channel(Long id, boolean syncPermissions, ChannelType type) {
        return new ChannelData(
                id,
                40L,
                30L,
                "channel-" + id,
                type,
                0,
                syncPermissions,
                0,
                new PermissionOverwrite(PermissionBit.VIEW_CHANNEL.mask(), 0L)
        );
    }

    private static final class FakeChannels implements ChannelRepositoryPort {
        private final List<ChannelData> values;

        private FakeChannels(ChannelData... values) {
            this.values = List.of(values);
        }

        @Override
        public ChannelData save(ChannelData channel) {
            return channel;
        }

        @Override
        public Optional<ChannelData> findById(Long channelId) {
            return values.stream().filter(channel -> channel.id().equals(channelId)).findFirst();
        }

        @Override
        public List<ChannelData> findByServerId(Long serverId) {
            return values.stream().filter(channel -> channel.serverId().equals(serverId)).toList();
        }
    }

    private static final class FakeCategories implements CategoryRepositoryPort {
        private final CategoryData value;

        private FakeCategories(CategoryData value) {
            this.value = value;
        }

        @Override
        public CategoryData save(CategoryData category) {
            return category;
        }

        @Override
        public Optional<CategoryData> findById(Long categoryId) {
            return value.id().equals(categoryId) ? Optional.of(value) : Optional.empty();
        }

        @Override
        public List<CategoryData> findByServerId(Long serverId) {
            return value.serverId().equals(serverId) ? List.of(value) : List.of();
        }
    }

    private static final class FakeMembers implements MemberRepositoryPort {
        private final long roleMask;

        private FakeMembers(long roleMask) {
            this.roleMask = roleMask;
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
            return List.of(roleMask);
        }

        @Override
        public List<MemberRolePermission> findRolePermissions(Long serverId, Long userId) {
            return List.of(new MemberRolePermission(9L, roleMask));
        }

        @Override
        public List<Long> findMemberIdsByRole(Long serverId, Long roleId) {
            return List.of();
        }
    }

    private static final class EmptyRoleOverwrites implements RolePermissionOverwriteRepositoryPort {
        @Override
        public java.util.Map<Long, PermissionOverwrite> findByTarget(
                PermissionOverwriteTarget target,
                Long targetId
        ) {
            return java.util.Map.of();
        }

        @Override
        public void replaceByTarget(
                PermissionOverwriteTarget target,
                Long targetId,
                java.util.Map<Long, PermissionOverwrite> overwrites
        ) {
        }
    }

    private static final class FakeRoleOverwrites implements RolePermissionOverwriteRepositoryPort {
        private final Map<Long, Map<Long, PermissionOverwrite>> channelOverwrites;

        private FakeRoleOverwrites(Map<Long, Map<Long, PermissionOverwrite>> channelOverwrites) {
            this.channelOverwrites = channelOverwrites;
        }

        @Override
        public Map<Long, PermissionOverwrite> findByTarget(PermissionOverwriteTarget target, Long targetId) {
            return target == PermissionOverwriteTarget.CHANNEL
                    ? channelOverwrites.getOrDefault(targetId, Map.of())
                    : Map.of();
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
