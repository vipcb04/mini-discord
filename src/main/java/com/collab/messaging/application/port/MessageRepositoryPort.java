package com.collab.messaging.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Outbound persistence port for messages and reactions (strictly Cursor-based, NO OFFSET).
 */
public interface MessageRepositoryPort {

    StoredMessage save(StoredMessage message);

    Optional<StoredMessage> findById(Long messageId);

    /**
     * Strictly Cursor-based history lookup ordered by Snowflake ID DESC (newest first).
     */
    List<StoredMessage> findChannelMessagesBefore(Long channelId, Long beforeId, int limit);

    void deleteById(Long messageId);

    int deleteLatestInChannel(Long channelId, int count);

    /**
     * Toggles a reaction (emoji) for a user on a message; returns true if added, false if removed.
     */
    boolean toggleReaction(Long messageId, Long userId, String emoji);

    Map<Long, List<StoredReaction>> findReactionsByMessageIds(List<Long> messageIds);

    void attachFiles(Long messageId, List<Long> fileIds);

    Map<Long, List<Long>> findFileIdsByMessageIds(List<Long> messageIds);

    record StoredMessage(
            Long id,
            Long channelId,
            Long senderId,
            String content,
            boolean edited,
            Instant createdAt,
            Instant updatedAt
    ) {}

    record StoredReaction(
            Long messageId,
            Long userId,
            String emoji
    ) {}
}
