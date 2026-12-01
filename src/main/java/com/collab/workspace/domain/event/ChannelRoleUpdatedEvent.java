package com.collab.workspace.domain.event;

import com.collab.shared.kernel.DomainEvent;

import java.util.Objects;
import java.util.Set;

public record ChannelRoleUpdatedEvent(Long serverId, Long channelId, Set<Long> affectedRoles)
        implements DomainEvent {
    public ChannelRoleUpdatedEvent {
        Objects.requireNonNull(serverId, "serverId must not be null");
        Objects.requireNonNull(channelId, "channelId must not be null");
        affectedRoles = Set.copyOf(Objects.requireNonNull(affectedRoles, "affectedRoles must not be null"));
    }
}
