package com.collab.workspace.application.port;

import java.util.List;

/**
 * [PUBLIC PORT - Owned by Member 1]
 * Exposes read-only workspace/channel metadata to Modules 2 & 3.
 */
public interface WorkspaceQueryPort {

    ChannelMetadata getChannelInfo(Long channelId);

    List<Long> getMemberIdsByRole(Long serverId, Long roleId);

    List<Long> getMemberIdsByServerId(Long serverId);

    List<Long> getServerIdsByMemberId(Long userId);

    List<Long> getChannelIdsByServerId(Long serverId);

    boolean isServerMember(Long serverId, Long userId);

    UserContact getUserContact(Long userId);

    record ChannelMetadata(
            Long channelId,
            Long serverId,
            String name,
            String channelType,
            int slowmodeSeconds
<<<<<<< Updated upstream:src/main/java/com/collab/workspace/application/port/WorkspaceQueryPort.java
    ) {}
=======
    ) {
    }

    record UserContact(Long userId, String email, String displayName) {}
>>>>>>> Stashed changes:src/main/java/com/collab/workspace/application/WorkspaceQueryPort.java
}
