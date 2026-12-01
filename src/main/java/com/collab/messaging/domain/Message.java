package com.collab.messaging.domain;

import java.time.Instant;
import java.util.List;

/**
 * Pure domain representation of a channel message.
 */
public record Message(
        Long id,
        Long channelId,
        Long senderId,
        String rawContent,
        String renderedContent,
        boolean edited,
        Instant createdAt,
        Instant updatedAt,
        List<ReactionSummary> reactions,
        List<Long> attachmentIds
) {
    public record ReactionSummary(
            String emoji,
            long count,
            boolean reactedByMe
    ) {}
}
