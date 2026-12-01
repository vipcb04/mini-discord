package com.collab.workspace.application;

import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;

import java.util.Objects;

/**
 * Application policy that resolves server-level permissions from assigned role masks.
 */
public final class ServerPermissionChecker {
    private final MemberRepositoryPort members;

    public ServerPermissionChecker(MemberRepositoryPort members) {
        this.members = Objects.requireNonNull(members);
    }

    public boolean hasServerPermission(Long userId, Long serverId, PermissionBit permission) {
        return members.findRoleMasks(serverId, userId).stream()
                .anyMatch(roleMask -> PermissionCalculator.has(roleMask, permission));
    }

    public void requireServerPermission(Long userId, Long serverId, PermissionBit permission) {
        if (!hasServerPermission(userId, serverId, permission)) {
            throw new ForbiddenOperationException();
        }
    }
}
