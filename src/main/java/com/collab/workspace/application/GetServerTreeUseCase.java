package com.collab.workspace.application;

import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.RolePermissionOverwriteRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.CategoryNode;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelFactoryRegistry;
import com.collab.workspace.domain.channel.ChannelLeaf;
import com.collab.workspace.domain.channel.ChannelNode;
import com.collab.workspace.domain.channel.ChannelTreeFilter;
import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.permission.PermissionOverwriteTarget;
import com.collab.workspace.domain.server.Server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class GetServerTreeUseCase {
    private final ServerRepositoryPort servers;
    private final CategoryRepositoryPort categories;
    private final ChannelRepositoryPort channels;
    private final PermissionQueryPort permissions;
    private final RolePermissionOverwriteRepositoryPort roleOverwrites;
    private final ChannelFactoryRegistry factories;
    private final PermissionCalculator calculator;

    public GetServerTreeUseCase(
            ServerRepositoryPort servers,
            CategoryRepositoryPort categories,
            ChannelRepositoryPort channels,
            PermissionQueryPort permissions,
            ChannelFactoryRegistry factories,
            PermissionCalculator calculator,
            RolePermissionOverwriteRepositoryPort roleOverwrites
    ) {
        this.servers = Objects.requireNonNull(servers);
        this.categories = Objects.requireNonNull(categories);
        this.channels = Objects.requireNonNull(channels);
        this.permissions = Objects.requireNonNull(permissions);
        this.roleOverwrites = Objects.requireNonNull(roleOverwrites);
        this.factories = Objects.requireNonNull(factories);
        this.calculator = Objects.requireNonNull(calculator);
    }

    public ServerTree execute(Long userId, Long serverId) {
        Server server = servers.findById(serverId)
                .orElseThrow(() -> new WorkspaceResourceNotFoundException("Server", serverId));
        List<CategoryData> categoryData = categories.findByServerId(serverId);
        List<ChannelData> channelData = channels.findByServerId(serverId);
        List<ChannelNode> visibleNodes = new ArrayList<>();
        Map<Long, Map<Long, PermissionOverwrite>> overwriteView = new HashMap<>();
        categoryData.forEach(category -> overwriteView.put(
                category.id(),
                roleOverwrites.findByTarget(PermissionOverwriteTarget.CATEGORY, category.id())
        ));
        channelData.forEach(channel -> overwriteView.put(
                channel.id(),
                roleOverwrites.findByTarget(PermissionOverwriteTarget.CHANNEL, channel.id())
        ));

        for (CategoryData category : categoryData) {
            CategoryNode composite = new CategoryNode(category.id(), category.name(), category.overwrite());
            for (ChannelData channel : channelData) {
                if (category.id().equals(channel.categoryId())) {
                    composite.addChild(toLeaf(channel));
                }
            }
            if (composite.children().isEmpty()) {
                visibleNodes.add(composite);
                continue;
            }
            ChannelNode visibleCategory = ChannelTreeFilter.visibleTree(
                    composite,
                    0L,
                    calculator,
                    node -> permissions.hasPermission(
                            userId,
                            node.id(),
                            com.collab.shared.kernel.PermissionBit.VIEW_CHANNEL
                    )
            );
            if (visibleCategory != null) {
                visibleNodes.add(visibleCategory);
            }
        }

        for (ChannelData channel : channelData) {
            if (channel.categoryId() == null) {
                ChannelNode visibleChannel = ChannelTreeFilter.visibleTree(
                        toLeaf(channel),
                        0L,
                        calculator,
                        node -> permissions.hasPermission(
                                userId,
                                node.id(),
                                com.collab.shared.kernel.PermissionBit.VIEW_CHANNEL
                        )
                );
                if (visibleChannel != null) {
                    visibleNodes.add(visibleChannel);
                }
            }
        }
        return new ServerTree(server, visibleNodes, overwriteView);
    }

    private ChannelLeaf toLeaf(ChannelData channel) {
        return factories.createChannel(
                channel.type(),
                channel.id(),
                channel.name(),
                null,
                channel.overwrite() == null ? PermissionOverwrite.EMPTY : channel.overwrite(),
                channel.syncPermissions()
        );
    }
}
