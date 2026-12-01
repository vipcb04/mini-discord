package com.collab.engagement.api;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import com.collab.engagement.infrastructure.webhook.WebhookAdapterFactory;
import com.collab.messaging.application.port.RealtimeBroadcastPort;
import com.collab.shared.kernel.ApiResponse;
import com.collab.workspace.application.WorkspaceQueryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

@RestController
@RequestMapping("/api/webhooks")
public class WebhookController {
    private final WebhookAdapterFactory factory;
    private final RealtimeBroadcastPort broadcastPort;
    private final WorkspaceQueryPort workspaceQuery;
    private final byte[] configuredToken;

    public WebhookController(
            WebhookAdapterFactory factory,
            RealtimeBroadcastPort broadcastPort,
            WorkspaceQueryPort workspaceQuery,
            @Value("${engagement.webhooks.token:local-demo-webhook-token}") String configuredToken) {
        this.factory = factory;
        this.broadcastPort = broadcastPort;
        this.workspaceQuery = workspaceQuery;
        this.configuredToken = configuredToken.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/{token}")
    public ApiResponse<WebhookPayloadAdapter.EmbedMessage> receive(
            @PathVariable String token,
            @RequestParam(defaultValue = "1") Long channelId,
            @RequestBody Map<String, Object> payload) {
        if (!MessageDigest.isEqual(configuredToken, token.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Webhook token không hợp lệ.");
        }
        workspaceQuery.getChannelInfo(channelId);
        WebhookPayloadAdapter adapter = factory.create(payload);
        WebhookPayloadAdapter.EmbedMessage message = adapter.adapt(payload);
        broadcastPort.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "WEBHOOK_EMBED",
                channelId,
                Map.of("author", message.author(), "title", message.title(),
                        "description", message.description(), "color", message.colorHex(),
                "source", adapter.sourceType())));
        return ApiResponse.ok(message);
    }
}
