package com.collab.messaging.application.port;

import java.time.Instant;
import java.util.List;

public interface MessageSearchQueryPort {
    List<SearchResult> search(String keyword, Long senderId, Long channelId, boolean withAttachment, int limit);

    record SearchResult(
            Long id,
            Long channelId,
            Long senderId,
            String content,
            Instant createdAt,
            boolean hasAttachment
    ) {}
}
