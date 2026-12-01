package com.collab.workspace.application;

import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.PermissionBit;

import java.util.Objects;

public final class ManageChannelUseCase {
    private final ChannelRepositoryPort channels;
    private final CategoryRepositoryPort categories;
    private final ServerPermissionChecker permissions;
    private final WorkspaceTransactionPort transactions;

    public ManageChannelUseCase(
            ChannelRepositoryPort channels,
            CategoryRepositoryPort categories,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions
    ) {
        this.channels = Objects.requireNonNull(channels);
        this.categories = Objects.requireNonNull(categories);
        this.permissions = Objects.requireNonNull(permissions);
        this.transactions = Objects.requireNonNull(transactions);
    }

    public ChannelData update(Long userId, Long channelId, String newName, Long newCategoryId, ChannelType newType) {
        return transactions.execute(() -> {
            ChannelData existing = channels.findById(channelId)
                    .orElseThrow(() -> new WorkspaceResourceNotFoundException("Channel", channelId));
            permissions.requireServerPermission(userId, existing.serverId(), PermissionBit.ADMIN);

            if (newCategoryId != null) {
                CategoryData targetCategory = categories.findById(newCategoryId)
                        .orElseThrow(() -> new WorkspaceResourceNotFoundException("Category", newCategoryId));
                if (!existing.serverId().equals(targetCategory.serverId())) {
                    throw new IllegalArgumentException("Category không thuộc cùng server.");
                }
            }

            ChannelData updated = new ChannelData(
                    existing.id(),
                    existing.serverId(),
                    newCategoryId,
                    newName.trim(),
                    newType != null ? newType : existing.type(),
                    existing.position(),
                    existing.syncPermissions(),
                    existing.slowmodeSeconds(),
                    existing.overwrite()
            );
            return channels.save(updated);
        });
    }

    public void delete(Long userId, Long channelId) {
        transactions.execute(() -> {
            ChannelData existing = channels.findById(channelId)
                    .orElseThrow(() -> new WorkspaceResourceNotFoundException("Channel", channelId));
            permissions.requireServerPermission(userId, existing.serverId(), PermissionBit.ADMIN);
            channels.deleteById(channelId);
            return null;
        });
    }
}
