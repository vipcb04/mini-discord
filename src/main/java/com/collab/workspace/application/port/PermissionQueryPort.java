package com.collab.workspace.application.port;

import com.collab.shared.kernel.PermissionBit;

/**
 * [PUBLIC PORT - Owned by Member 1]
 * Modules 2 & 3 MUST check channel permissions ONLY through this interface.
 */
public interface PermissionQueryPort {
    boolean hasPermission(Long userId, Long channelId, PermissionBit permission);
}
