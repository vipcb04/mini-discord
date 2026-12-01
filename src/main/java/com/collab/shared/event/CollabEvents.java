package com.collab.shared.event;

import java.time.Instant;
import java.util.List;

/**
 * Shared Domain Events exchanged asynchronously via RabbitMQ.
 */
public final class CollabEvents {

    private CollabEvents() {}

    public record MessageCreatedEvent(
            Long messageId,
            Long channelId,
            Long senderId,
            String content,
            Instant occurredAt
    ) {}

    public record MentionDetectedEvent(
            Long messageId,
            Long channelId,
            Long senderId,
            List<Long> targetUserIds,
            String snippet,
            Instant occurredAt
    ) {}

    public record ChannelRoleUpdatedEvent(
            Long serverId,
            Long channelId,
            List<Long> affectedRoleIds,
            Instant occurredAt
    ) {}

    public record MemberModeratedEvent(
            Long serverId,
            Long actorId,
            Long targetUserId,
            String action,
            Instant occurredAt
    ) {
        public MemberModeratedEvent {
            if (serverId == null || actorId == null || targetUserId == null || action == null || occurredAt == null) {
                throw new IllegalArgumentException("Member moderation event fields must not be null");
            }
        }
    }
}
