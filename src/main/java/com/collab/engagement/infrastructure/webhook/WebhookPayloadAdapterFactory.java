package com.collab.engagement.infrastructure.webhook;

import com.collab.engagement.domain.WebhookPayloadAdapter;

import java.util.Map;

public interface WebhookPayloadAdapterFactory {
    boolean supports(Map<String, Object> payload);
    WebhookPayloadAdapter create();
}
