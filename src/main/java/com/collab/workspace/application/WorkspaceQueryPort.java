package com.collab.workspace.application;

import com.collab.workspace.domain.channel.ChannelType;

import java.util.List;

/**
 * Public read-only workspace query contract for other modules.
 */
public interface WorkspaceQueryPort {
    ChannelMetadata getChannelInfo(Long channelId);

    List<Long> getMemberIdsByRole(Long serverId, Long roleId);

    record ChannelMetadata(
            Long id,
            Long serverId,
            String name,
            ChannelType type,
            int slowmodeSeconds
    ) {
    }
}
