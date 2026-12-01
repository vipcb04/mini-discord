package com.collab.workspace.application;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.CategoryNode;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelFactoryRegistry;
import com.collab.workspace.domain.channel.ChannelLeaf;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.PermissionBit;

import java.util.Objects;

public final class CreateChannelUseCase {
    private final ServerRepositoryPort servers;
    private final CategoryRepositoryPort categories;
    private final ChannelRepositoryPort channels;
    private final ServerPermissionChecker permissions;
    private final WorkspaceTransactionPort transactions;
    private final ChannelFactoryRegistry factories;
    private final SnowflakeIdGenerator ids;

    public CreateChannelUseCase(
            ServerRepositoryPort servers,
            CategoryRepositoryPort categories,
            ChannelRepositoryPort channels,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            ChannelFactoryRegistry factories,
            SnowflakeIdGenerator ids
    ) {
        this.servers = Objects.requireNonNull(servers);
        this.categories = Objects.requireNonNull(categories);
        this.channels = Objects.requireNonNull(channels);
        this.permissions = Objects.requireNonNull(permissions);
        this.transactions = Objects.requireNonNull(transactions);
        this.factories = Objects.requireNonNull(factories);
        this.ids = Objects.requireNonNull(ids);
    }

    public ChannelData execute(
            Long userId,
            Long serverId,
            Long categoryId,
            String name,
            ChannelType type,
            int position,
            int slowmodeSeconds
    ) {
        return transactions.execute(() -> {
            if (servers.findById(serverId).isEmpty()) {
                throw new WorkspaceResourceNotFoundException("Server", serverId);
            }
            permissions.requireServerPermission(userId, serverId, PermissionBit.ADMIN);

            CategoryData categoryData = null;
            CategoryNode parent = null;
            if (categoryId != null) {
                categoryData = categories.findById(categoryId)
                        .filter(category -> category.serverId().equals(serverId))
                        .orElseThrow(() -> new WorkspaceResourceNotFoundException("Category", categoryId));
                parent = new CategoryNode(categoryData.id(), categoryData.name(), categoryData.overwrite());
            }

            ChannelLeaf leaf = factories.createChannel(type, ids.nextId(), name, parent);
            if (categoryData != null) {
                leaf.configurePermissions(leaf.overwrite(), categoryData.syncDefault());
            }
            return channels.save(new ChannelData(
                    leaf.id(),
                    serverId,
                    categoryId,
                    leaf.name(),
                    type,
                    position,
                    leaf.syncPermissions(),
                    slowmodeSeconds,
                    leaf.overwrite()
            ));
        });
    }
}
