package com.collab.workspace.application;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.WorkspaceTransactionPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;

import java.util.Objects;

public final class CreateCategoryUseCase {
    private final ServerRepositoryPort servers;
    private final CategoryRepositoryPort categories;
    private final ServerPermissionChecker permissions;
    private final WorkspaceTransactionPort transactions;
    private final SnowflakeIdGenerator ids;

    public CreateCategoryUseCase(
            ServerRepositoryPort servers,
            CategoryRepositoryPort categories,
            ServerPermissionChecker permissions,
            WorkspaceTransactionPort transactions,
            SnowflakeIdGenerator ids
    ) {
        this.servers = Objects.requireNonNull(servers);
        this.categories = Objects.requireNonNull(categories);
        this.permissions = Objects.requireNonNull(permissions);
        this.transactions = Objects.requireNonNull(transactions);
        this.ids = Objects.requireNonNull(ids);
    }

    public CategoryData execute(
            Long userId,
            Long serverId,
            String name,
            int position,
            boolean syncDefault,
            PermissionOverwrite overwrite
    ) {
        return transactions.execute(() -> {
            requireServer(serverId);
            permissions.requireServerPermission(userId, serverId, PermissionBit.ADMIN);
            return categories.save(new CategoryData(
                    ids.nextId(),
                    serverId,
                    name,
                    position,
                    syncDefault,
                    overwrite
            ));
        });
    }

    private void requireServer(Long serverId) {
        if (servers.findById(serverId).isEmpty()) {
            throw new WorkspaceResourceNotFoundException("Server", serverId);
        }
    }
}
