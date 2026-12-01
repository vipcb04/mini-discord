package com.collab.workspace.infrastructure;

import com.collab.workspace.application.WorkspaceQueryPort;
import com.collab.workspace.application.WorkspaceResourceNotFoundException;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.channel.ChannelData;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class WorkspaceQueryAdapter implements WorkspaceQueryPort {
    private final ChannelRepositoryPort channels;
    private final MemberRepositoryPort members;
    private final UserRepositoryPort users;

    public WorkspaceQueryAdapter(
            ChannelRepositoryPort channels,
            MemberRepositoryPort members,
            UserRepositoryPort users) {
        this.channels = Objects.requireNonNull(channels);
        this.members = Objects.requireNonNull(members);
        this.users = Objects.requireNonNull(users);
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

    @Override
    public List<Long> getMemberIdsByServerId(Long serverId) {
        return members.findMemberIdsByServerId(serverId);
    }

    @Override
    public List<Long> getServerIdsByMemberId(Long userId) {
        return members.findServerIdsByMemberId(userId);
    }

    @Override
    public List<Long> getChannelIdsByServerId(Long serverId) {
        return channels.findByServerId(serverId).stream()
                .map(ChannelData::id)
                .toList();
    }

    @Override
    public boolean isServerMember(Long serverId, Long userId) {
        return members.existsMember(serverId, userId);
    }

    @Override
    public UserContact getUserContact(Long userId) {
        return users.findById(userId)
                .map(user -> new UserContact(user.id(), user.email(), user.displayName()))
                .orElseThrow(() -> new WorkspaceResourceNotFoundException("User", userId));
    }
}
