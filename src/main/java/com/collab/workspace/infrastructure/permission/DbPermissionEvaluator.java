package com.collab.workspace.infrastructure.permission;

import com.collab.workspace.application.PermissionMaskProvider;
import com.collab.workspace.application.WorkspaceResourceNotFoundException;
import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.RolePermissionOverwriteRepositoryPort;
import com.collab.workspace.application.port.MemberRolePermission;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.ChannelFactoryRegistry;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.permission.PermissionOverwriteTarget;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class DbPermissionEvaluator implements PermissionMaskProvider {
    private final ChannelRepositoryPort channels;
    private final CategoryRepositoryPort categories;
    private final MemberRepositoryPort members;
    private final RolePermissionOverwriteRepositoryPort roleOverwrites;
    private final ChannelFactoryRegistry channelFactories;
    private final PermissionCalculator permissionCalculator;

    public DbPermissionEvaluator(
            ChannelRepositoryPort channels,
            CategoryRepositoryPort categories,
            MemberRepositoryPort members,
            RolePermissionOverwriteRepositoryPort roleOverwrites,
            ChannelFactoryRegistry channelFactories,
            PermissionCalculator permissionCalculator
    ) {
        this.channels = Objects.requireNonNull(channels);
        this.categories = Objects.requireNonNull(categories);
        this.members = Objects.requireNonNull(members);
        this.roleOverwrites = Objects.requireNonNull(roleOverwrites);
        this.channelFactories = Objects.requireNonNull(channelFactories);
        this.permissionCalculator = Objects.requireNonNull(permissionCalculator);
    }

    @Override
    public boolean hasPermission(Long userId, Long channelId, PermissionBit permission) {
        return PermissionCalculator.has(getEffectiveMask(userId, channelId), permission);
    }

    @Override
    public long getEffectiveMask(Long userId, Long channelId) {
        ChannelData channel = channels.findById(channelId)
                .orElseThrow(() -> new WorkspaceResourceNotFoundException("Channel", channelId));
        CategoryData category = channel.categoryId() == null
                ? null
                : categories.findById(channel.categoryId())
                        .orElseThrow(() -> new WorkspaceResourceNotFoundException("Category", channel.categoryId()));
        List<MemberRolePermission> assignedRoles = members.findRolePermissions(channel.serverId(), userId);
        Map<Long, PermissionOverwrite> categoryRoleOverwrites = category == null
                ? Map.of()
                : roleOverwrites.findByTarget(PermissionOverwriteTarget.CATEGORY, category.id());
        Map<Long, PermissionOverwrite> channelRoleOverwrites = channel.syncPermissions() && category != null
                ? Map.of()
                : roleOverwrites.findByTarget(PermissionOverwriteTarget.CHANNEL, channel.id());
        PermissionOverwrite categoryBase = category == null ? PermissionOverwrite.EMPTY : category.overwrite();
        boolean inheritsCategory = channel.syncPermissions() && category != null;
        PermissionOverwrite channelBase = inheritsCategory ? PermissionOverwrite.EMPTY : channel.overwrite();

        long baseRoleMask = assignedRoles.stream()
                .map(MemberRolePermission::permissions)
                .reduce(0L, (combined, mask) -> combined | mask);
        PermissionOverwrite roleCategory = combineRoleOverwrites(assignedRoles, categoryRoleOverwrites);
        PermissionOverwrite roleChannel = combineRoleOverwrites(assignedRoles, channelRoleOverwrites);
        PermissionOverwrite categoryOverwrite = categoryBase.then(roleCategory);
        PermissionOverwrite channelOverwrite = channelBase.then(roleChannel);

        long effectiveMask = PermissionCalculator.compute(baseRoleMask, categoryOverwrite, channelOverwrite);
        return channelFactories.createChannel(
                channel.type(),
                channel.id(),
                channel.name(),
                null,
                PermissionOverwrite.EMPTY,
                false
        ).effectiveMask(effectiveMask, permissionCalculator);
    }

    private static PermissionOverwrite combineRoleOverwrites(
            List<MemberRolePermission> roles,
            Map<Long, PermissionOverwrite> overwrites
    ) {
        long allow = 0L;
        long deny = 0L;
        for (MemberRolePermission role : roles) {
            PermissionOverwrite overwrite = overwrites.get(role.roleId());
            if (overwrite != null) {
                allow |= overwrite.allow();
                deny |= overwrite.deny();
            }
        }
        return new PermissionOverwrite(allow, deny & ~allow);
    }
}
