package com.collab.workspace.application;

import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.permission.PermissionBit;

import java.util.List;
import java.util.Objects;

public final class ManageCategoryUseCase {
    private final CategoryRepositoryPort categories;
    private final ChannelRepositoryPort channels;
    private final ServerPermissionChecker permissions;
    private final WorkspaceTransactionPort transactions;

    public ManageCategoryUseCase(
            CategoryRepositoryPort categories,
            ChannelRepositoryPort channels,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions
    ) {
        this.categories = Objects.requireNonNull(categories);
        this.channels = Objects.requireNonNull(channels);
        this.permissions = Objects.requireNonNull(permissions);
        this.transactions = Objects.requireNonNull(transactions);
    }

    public CategoryData rename(Long userId, Long categoryId, String newName) {
        return transactions.execute(() -> {
            CategoryData existing = categories.findById(categoryId)
                    .orElseThrow(() -> new WorkspaceResourceNotFoundException("Category", categoryId));
            permissions.requireServerPermission(userId, existing.serverId(), PermissionBit.ADMIN);
            CategoryData updated = new CategoryData(
                    existing.id(),
                    existing.serverId(),
                    newName.trim(),
                    existing.position(),
                    existing.syncDefault(),
                    existing.overwrite()
            );
            return categories.save(updated);
        });
    }

    public void delete(Long userId, Long categoryId) {
        transactions.execute(() -> {
            CategoryData existing = categories.findById(categoryId)
                    .orElseThrow(() -> new WorkspaceResourceNotFoundException("Category", categoryId));
            permissions.requireServerPermission(userId, existing.serverId(), PermissionBit.ADMIN);

            // Detach child channels to top-level (Discord behavior: deleting a category keeps its channels)
            List<ChannelData> serverChannels = channels.findByServerId(existing.serverId());
            for (ChannelData ch : serverChannels) {
                if (categoryId.equals(ch.categoryId())) {
                    channels.save(new ChannelData(
                            ch.id(),
                            ch.serverId(),
                            null,
                            ch.name(),
                            ch.type(),
                            ch.position(),
                            ch.syncPermissions(),
                            ch.slowmodeSeconds(),
                            ch.overwrite()
                    ));
                }
            }
            categories.deleteById(categoryId);
            return null;
        });
    }
}
