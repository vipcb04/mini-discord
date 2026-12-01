package com.collab.engagement.infrastructure.webhook;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GitHubPushWebhookAdapterFactory implements WebhookPayloadAdapterFactory {
    private final GitHubPushWebhookAdapter adapter;

    public GitHubPushWebhookAdapterFactory(GitHubPushWebhookAdapter adapter) {
        this.adapter = adapter;
    }

    @Override
    public boolean supports(Map<String, Object> payload) {
        return payload.containsKey("ref")
                || payload.containsKey("repository")
                || payload.containsKey("head_commit");
    }

    @Override
    public WebhookPayloadAdapter create() {
        return adapter;
    }
}
