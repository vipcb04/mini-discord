package com.collab.engagement.application.port;

import com.collab.engagement.domain.MessageSearchSpecification;

import java.time.Instant;
import java.util.List;

public interface MessageSearchPort {
    List<SearchResult> search(MessageSearchSpecification specification, int limit);

    record SearchResult(
            Long messageId,
            Long channelId,
            Long senderId,
            String content,
            Instant createdAt,
            boolean hasAttachments
    ) {}
}
