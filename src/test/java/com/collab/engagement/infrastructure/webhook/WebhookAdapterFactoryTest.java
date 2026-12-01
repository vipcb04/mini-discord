package com.collab.engagement.infrastructure.webhook;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class WebhookAdapterFactoryTest {
    private final WebhookAdapterFactory factory = new WebhookAdapterFactory(List.of(
            new GitHubPushWebhookAdapterFactory(new GitHubPushWebhookAdapter()),
            new SystemAlertWebhookAdapterFactory(new SystemAlertWebhookAdapter())));

    @Test
    void adaptsGitHubPushIntoCommitCard() {
        var adapter = factory.create(Map.of(
                "ref", "refs/heads/dev",
                "repository", Map.of("full_name", "team/mini-discord"),
                "head_commit", Map.of("message", "Connect engagement module")));

        var message = adapter.adapt(Map.of(
                "ref", "refs/heads/dev",
                "repository", Map.of("full_name", "team/mini-discord"),
                "head_commit", Map.of("message", "Connect engagement module")));

        assertThat(adapter.sourceType()).isEqualTo("github_push");
        assertThat(message.title()).isEqualTo("New commit on team/mini-discord/dev");
        assertThat(message.description()).isEqualTo("Connect engagement module");
    }

    @Test
    void adaptsSystemAlertIntoCard() {
        var adapter = factory.create(Map.of("title", "Deploy", "message", "Build passed"));

        assertThat(adapter.adapt(Map.of("title", "Deploy", "message", "Build passed")).title())
                .isEqualTo("Deploy");
        assertThat(adapter.sourceType()).isEqualTo("system_alert");
    }
}
