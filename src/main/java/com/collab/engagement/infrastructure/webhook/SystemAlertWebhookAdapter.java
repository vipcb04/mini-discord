package com.collab.engagement.infrastructure.webhook;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SystemAlertWebhookAdapter implements WebhookPayloadAdapter {
    @Override public String sourceType() { return "system_alert"; }

    @Override
    public EmbedMessage adapt(Map<String, Object> rawPayload) {
        return new EmbedMessage(
                String.valueOf(rawPayload.getOrDefault("title", "System Alert")),
                String.valueOf(rawPayload.getOrDefault("message", "No details provided")),
                String.valueOf(rawPayload.getOrDefault("source", "System")),
                String.valueOf(rawPayload.getOrDefault("color", "#F59E0B")));
    }
}
