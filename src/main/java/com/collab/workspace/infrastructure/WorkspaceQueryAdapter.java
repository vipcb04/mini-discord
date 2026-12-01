package com.collab.workspace.infrastructure;

import com.collab.workspace.application.WorkspaceQueryPort;
import com.collab.workspace.application.WorkspaceResourceNotFoundException;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.domain.channel.ChannelData;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class WorkspaceQueryAdapter implements WorkspaceQueryPort {
    private final ChannelRepositoryPort channels;
    private final MemberRepositoryPort members;

    public WorkspaceQueryAdapter(ChannelRepositoryPort channels, MemberRepositoryPort members) {
        this.channels = Objects.requireNonNull(channels);
        this.members = Objects.requireNonNull(members);
    }

    @Override
    public ChannelMetadata getChannelInfo(Long channelId) {
        ChannelData channel = channels.findById(channelId)
                .orElseThrow(() -> new WorkspaceResourceNotFoundException("Channel", channelId));
        return new ChannelMetadata(
                channel.id(),
                channel.serverId(),
                channel.name(),
                channel.type(),
                channel.slowmodeSeconds()
        );
    }

    @Override
    public List<Long> getMemberIdsByRole(Long serverId, Long roleId) {
        return members.findMemberIdsByRole(serverId, roleId);
    }
}
