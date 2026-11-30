package com.collab.workspace.infrastructure;

import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.port.PermissionQueryPort;
import com.collab.workspace.application.port.WorkspaceQueryPort;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * [GoF CACHING PROXY PATTERN - Starter Stub for Member 1]
 * TODO (Member 1): Wrap real DB PermissionEvaluator with Redis Cache-Aside lookup & invalidation.
 */
@Component
public class CachedPermissionEvaluatorProxy implements PermissionQueryPort, WorkspaceQueryPort {

    @Override
    public boolean hasPermission(Long userId, Long channelId, PermissionBit permission) {
        // Starter stub returns true so Member 2 & 3 can develop in parallel immediately
        return true;
    }

    @Override
    public ChannelMetadata getChannelInfo(Long channelId) {
        return new ChannelMetadata(channelId, 1L, "general", "TEXT", 0);
    }

    @Override
    public List<Long> getMemberIdsByRole(Long serverId, Long roleId) {
        return List.of();
    }
}
