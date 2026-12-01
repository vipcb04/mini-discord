package com.collab.engagement.infrastructure.webhook;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SystemAlertWebhookAdapterFactory implements WebhookPayloadAdapterFactory {
    private final SystemAlertWebhookAdapter adapter;

    public SystemAlertWebhookAdapterFactory(SystemAlertWebhookAdapter adapter) {
        this.adapter = adapter;
    }

    @Override
    public boolean supports(Map<String, Object> payload) {
        return !payload.containsKey("ref")
                && !payload.containsKey("repository")
                && !payload.containsKey("head_commit");
    }

    @Override
    public WebhookPayloadAdapter create() {
        return adapter;
    }
}
