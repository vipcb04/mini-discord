package com.collab.engagement.infrastructure.webhook;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GitHubPushWebhookAdapter implements WebhookPayloadAdapter {
    @Override public String sourceType() { return "github_push"; }

    @Override
    public EmbedMessage adapt(Map<String, Object> rawPayload) {
        String ref = String.valueOf(rawPayload.getOrDefault("ref", "refs/heads/unknown"));
        String branch = ref.substring(ref.lastIndexOf('/') + 1);
        Object repository = rawPayload.get("repository");
        String repo = repository instanceof Map<?, ?> map
                ? String.valueOf(((Map<?, ?>) map).get("full_name") == null
                        ? "unknown/repository" : ((Map<?, ?>) map).get("full_name"))
                : "unknown/repository";
        Object headCommit = rawPayload.get("head_commit");
        String title = "New commit on " + repo + "/" + branch;
        String description = headCommit instanceof Map<?, ?> commit
                ? String.valueOf(((Map<?, ?>) commit).get("message") == null
                        ? "A new commit was pushed" : ((Map<?, ?>) commit).get("message"))
                : "A GitHub push was received";
        return new EmbedMessage(title, description, "GitHub", "#5865F2");
    }
}
