package com.collab.engagement.infrastructure.webhook;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class WebhookAdapterFactory {
    private final List<WebhookPayloadAdapterFactory> factories;

    public WebhookAdapterFactory(List<WebhookPayloadAdapterFactory> factories) {
        this.factories = factories;
    }

    public WebhookPayloadAdapter create(Map<String, Object> payload) {
        return factories.stream()
                .filter(factory -> factory.supports(payload))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No webhook adapter factory supports this payload"))
                .create();
    }
}
