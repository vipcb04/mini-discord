package com.collab.engagement.infrastructure.webhook;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SystemAlertWebhookAdapter implements WebhookPayloadAdapter {
    @Override
    public String sourceType() {
        return "system-alert";
    }

    @Override
    public EmbedMessage adapt(Map<String, Object> rawPayload) {
        return new EmbedMessage(
                text(rawPayload.get("title"), "System Alert"),
                text(rawPayload.get("message"), "An alert was received."),
                text(rawPayload.get("source"), "System"),
                "#ED4245"
        );
    }

    private String text(Object value, String fallback) {
        return value instanceof String text && !text.isBlank() ? text : fallback;
    }
}
