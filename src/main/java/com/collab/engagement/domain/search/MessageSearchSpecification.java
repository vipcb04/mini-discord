package com.collab.engagement.domain.search;

import java.util.ArrayList;
import java.util.List;

/** Composite-friendly specification for filters applied to message search results. */
public final class MessageSearchSpecification {
    private final String keyword;
    private final Long senderId;
    private final Long channelId;
    private final boolean withAttachment;

    public MessageSearchSpecification(String keyword, Long senderId, Long channelId, boolean withAttachment) {
        this.keyword = keyword == null ? "" : keyword.trim();
        this.senderId = senderId;
        this.channelId = channelId;
        this.withAttachment = withAttachment;
    }

    public boolean matches(SearchableMessage message) {
        if (!keyword.isEmpty() && !message.content().toLowerCase().contains(keyword.toLowerCase())) return false;
        if (senderId != null && !senderId.equals(message.senderId())) return false;
        if (channelId != null && !channelId.equals(message.channelId())) return false;
        if (withAttachment && !message.hasAttachment()) return false;
        return true;
    }

    public String keyword() { return keyword; }
    public Long senderId() { return senderId; }
    public Long channelId() { return channelId; }
    public boolean withAttachment() { return withAttachment; }

    public record SearchableMessage(Long id, Long channelId, Long senderId, String content, boolean hasAttachment) {}
}
