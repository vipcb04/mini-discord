package com.collab.workspace.application;

import com.collab.workspace.domain.permission.PermissionBit;

public interface PermissionEvaluator {
    boolean hasPermission(Long userId, Long channelId, PermissionBit permission);
}
