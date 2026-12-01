package com.collab.workspace.application.port;

import com.collab.workspace.domain.channel.ChannelData;

import java.util.List;
import java.util.Optional;

public interface ChannelRepositoryPort {
    ChannelData save(ChannelData channel);

    Optional<ChannelData> findById(Long channelId);

    List<ChannelData> findByServerId(Long serverId);

    default void deleteById(Long channelId) {
        throw new UnsupportedOperationException("deleteById not implemented");
    }
}
