package com.collab.messaging.domain;

import java.time.Instant;
import java.util.List;

/**
 * Pure domain representation of a channel or DM message.
 */
public record Message(
        Long id,
        Long channelId,
        Long senderId,
        String rawContent,
        String renderedContent,
        boolean edited,
        boolean pinned,
        Instant createdAt,
        Instant updatedAt,
        List<ReactionSummary> reactions
) {
    public Message(
            Long id,
            Long channelId,
            Long senderId,
            String rawContent,
            String renderedContent,
            boolean edited,
            Instant createdAt,
            Instant updatedAt,
            List<ReactionSummary> reactions
    ) {
        this(id, channelId, senderId, rawContent, renderedContent, edited, false, createdAt, updatedAt, reactions);
    }

    public record ReactionSummary(
            String emoji,
            long count,
            boolean reactedByMe
    ) {}
}
