package com.collab.workspace.application;

public interface PermissionMaskProvider extends PermissionEvaluator {
    long getEffectiveMask(Long userId, Long channelId);
}
