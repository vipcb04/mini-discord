package com.collab.workspace.application;

import com.collab.shared.kernel.PermissionBit;

/**
 * Public permission query contract for other modules.
 */
public interface PermissionQueryPort {
    boolean hasPermission(Long userId, Long channelId, PermissionBit perm);
}
