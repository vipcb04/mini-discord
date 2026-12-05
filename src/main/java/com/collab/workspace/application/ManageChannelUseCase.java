package com.collab.workspace.application;

import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.EventPublisherPort;
import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelFactoryRegistry;
import com.collab.workspace.domain.channel.ChannelLeaf;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.event.ChannelRoleUpdatedEvent;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class ManageChannelUseCase {
    private final ChannelRepositoryPort channels;
    private final CategoryRepositoryPort categories;
    private final ServerPermissionChecker permissions;
    private final WorkspaceTransactionPort transactions;
    private final RoleRepositoryPort roles;
    private final EventPublisherPort events;
    private final ChannelFactoryRegistry factories;

    public ManageChannelUseCase(
            ChannelRepositoryPort channels,
            CategoryRepositoryPort categories,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            RoleRepositoryPort roles,
            EventPublisherPort events,
            ChannelFactoryRegistry factories
    ) {
        this.channels = Objects.requireNonNull(channels);
        this.categories = Objects.requireNonNull(categories);
        this.permissions = Objects.requireNonNull(permissions);
        this.transactions = Objects.requireNonNull(transactions);
        this.roles = Objects.requireNonNull(roles);
        this.events = Objects.requireNonNull(events);
        this.factories = Objects.requireNonNull(factories);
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

            ChannelType resolvedType = newType != null ? newType : existing.type();
            PermissionOverwrite resolvedOverwrite = existing.overwrite();
            if (resolvedType != existing.type()) {
                ChannelLeaf template = factories.createChannel(
                        resolvedType,
                        existing.id(),
                        newName.trim(),
                        null,
                        PermissionOverwrite.EMPTY,
                        existing.syncPermissions()
                );
                resolvedOverwrite = template.overwrite();
            }

            ChannelData updated = new ChannelData(
                    existing.id(),
                    existing.serverId(),
                    newCategoryId,
                    newName.trim(),
                    resolvedType,
                    existing.position(),
                    existing.syncPermissions(),
                    existing.slowmodeSeconds(),
                    resolvedOverwrite
            );
            ChannelData saved = channels.save(updated);
            publishInvalidation(saved.serverId(), saved.id());
            return saved;
        });
    }

    public void delete(Long userId, Long channelId) {
        transactions.execute(() -> {
            ChannelData existing = channels.findById(channelId)
                    .orElseThrow(() -> new WorkspaceResourceNotFoundException("Channel", channelId));
            permissions.requireServerPermission(userId, existing.serverId(), PermissionBit.ADMIN);
            channels.deleteById(channelId);
            publishInvalidation(existing.serverId(), channelId);
            return null;
        });
    }

    private void publishInvalidation(Long serverId, Long channelId) {
        Set<Long> affectedRoles = roles.findByServerId(serverId).stream()
                .map(role -> role.id())
                .collect(Collectors.toUnmodifiableSet());
        events.publish(new ChannelRoleUpdatedEvent(serverId, channelId, affectedRoles));
    }
}
