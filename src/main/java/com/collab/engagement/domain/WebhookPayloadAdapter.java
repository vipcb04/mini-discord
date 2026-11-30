package com.collab.engagement.domain;

import java.util.Map;

/**
 * [GoF ADAPTER PATTERN - Owned by Member 3]
 * Normalizes external webhook payloads (GitHub Push JSON, Generic System Alert JSON) into uniform EmbedMessage.
 */
public interface WebhookPayloadAdapter {
    String sourceType();
    EmbedMessage adapt(Map<String, Object> rawPayload);

    record EmbedMessage(String title, String description, String author, String colorHex) {}
}
