package com.collab.engagement.infrastructure.webhook;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class GitHubPushWebhookAdapter implements WebhookPayloadAdapter {
    @Override
    public String sourceType() {
        return "github";
    }

    @Override
    public EmbedMessage adapt(Map<String, Object> rawPayload) {
        Map<?, ?> repository = asMap(rawPayload.get("repository"));
        Map<?, ?> pusher = asMap(rawPayload.get("pusher"));
        List<?> commits = rawPayload.get("commits") instanceof List<?> values ? values : List.of();
        String repositoryName = string(repository.get("full_name"), string(repository.get("name"), "GitHub"));
        String branch = string(rawPayload.get("ref"), "branch").replaceFirst("^refs/heads/", "");
        String lastCommit = commits.isEmpty()
                ? "No commit details were included."
                : string(asMap(commits.get(commits.size() - 1)).get("message"), "Commit pushed");
        String commitUrl = commits.isEmpty()
                ? ""
                : string(asMap(commits.get(commits.size() - 1)).get("url"), "");
        String description = commits.size() + " commit(s) pushed to " + branch + ":\n" + lastCommit;
        if (!commitUrl.isBlank()) {
            description += "\n" + commitUrl;
        }
        return new EmbedMessage(
                "GitHub Push · " + repositoryName,
                description,
                string(pusher.get("name"), "GitHub"),
                "#5865F2"
        );
    }

    private Map<?, ?> asMap(Object value) {
        return value instanceof Map<?, ?> map ? map : Map.of();
    }

    private String string(Object value, String fallback) {
        return value instanceof String text && !text.isBlank() ? text : fallback;
    }
}
