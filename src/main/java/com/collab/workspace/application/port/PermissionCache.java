package com.collab.workspace.application.port;

import java.util.OptionalLong;
import java.util.Set;

public interface PermissionCache {
    OptionalLong get(Long userId, Long channelId);

    void put(Long userId, Long channelId, long mask);

    void invalidateChannel(Long channelId);

    void invalidateRoles(Long serverId, Set<Long> roleIds);
}
