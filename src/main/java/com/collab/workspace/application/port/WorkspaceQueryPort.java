package com.collab.workspace.application.port;

import java.util.List;

/**
 * [PUBLIC PORT - Owned by Member 1]
 * Exposes read-only workspace/channel metadata to Modules 2 & 3.
 */
public interface WorkspaceQueryPort {

    ChannelMetadata getChannelInfo(Long channelId);

    List<Long> getMemberIdsByRole(Long serverId, Long roleId);

    record ChannelMetadata(
            Long channelId,
            Long serverId,
            String name,
            String channelType,
            int slowmodeSeconds
    ) {}
}
