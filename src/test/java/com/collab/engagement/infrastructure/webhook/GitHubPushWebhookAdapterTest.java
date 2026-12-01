package com.collab.engagement.infrastructure.webhook;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GitHubPushWebhookAdapterTest {
    @Test
    void adaptsPushPayloadToReadableEmbed() {
        GitHubPushWebhookAdapter adapter = new GitHubPushWebhookAdapter();
        Map<String, Object> payload = Map.of(
                "ref", "refs/heads/main",
                "repository", Map.of("full_name", "vipcb04/mini-discord"),
                "pusher", Map.of("name", "developer"),
                "commits", List.of(Map.of(
                        "message", "Add presence endpoint",
                        "url", "https://github.com/vipcb04/mini-discord/commit/abc"
                ))
        );

        WebhookPayloadAdapter.EmbedMessage embed = adapter.adapt(payload);

        assertEquals("GitHub Push · vipcb04/mini-discord", embed.title());
        assertTrue(embed.description().contains("Add presence endpoint"));
        assertTrue(embed.description().contains("main"));
        assertEquals("developer", embed.author());
    }
}
