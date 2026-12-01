package com.collab.engagement.application;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class WebhookPayloadAdapterFactory {
    private final List<WebhookPayloadAdapter> adapters;

    public WebhookPayloadAdapterFactory(List<WebhookPayloadAdapter> adapters) {
        this.adapters = adapters;
    }

    public WebhookPayloadAdapter select(String eventName, Map<String, Object> payload) {
        String requestedType = "push".equalsIgnoreCase(eventName)
                || payload.containsKey("commits")
                ? "github"
                : "system-alert";
        return adapters.stream()
                .filter(adapter -> adapter.sourceType().equals(requestedType))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No webhook adapter for " + requestedType));
    }
}
