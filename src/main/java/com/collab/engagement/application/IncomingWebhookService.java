package com.collab.engagement.application;

import com.collab.engagement.domain.WebhookPayloadAdapter;
import com.collab.messaging.application.port.RealtimeBroadcastPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class IncomingWebhookService {
    private final WebhookPayloadAdapterFactory adapterFactory;
    private final RealtimeBroadcastPort realtimeBroadcast;
    private final String expectedToken;
    private final String configuredChannelId;

    public IncomingWebhookService(
            WebhookPayloadAdapterFactory adapterFactory,
            RealtimeBroadcastPort realtimeBroadcast,
            @Value("${engagement.webhook.token:}") String expectedToken,
            @Value("${engagement.webhook.channel-id:}") String configuredChannelId
    ) {
        this.adapterFactory = adapterFactory;
        this.realtimeBroadcast = realtimeBroadcast;
        this.expectedToken = expectedToken;
        this.configuredChannelId = configuredChannelId;
    }

    public void receive(String token, String eventName, Map<String, Object> payload) {
        if (expectedToken.isBlank() || !MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8)
        )) {
            throw new AccessDeniedException("Webhook token không hợp lệ.");
        }
        if (configuredChannelId.isBlank()) {
            throw new IllegalStateException("Chưa cấu hình engagement.webhook.channel-id.");
        }
        Long channelId = Long.valueOf(configuredChannelId);
        WebhookPayloadAdapter.EmbedMessage embed = adapterFactory.select(eventName, payload).adapt(payload);
        Map<String, Object> card = new LinkedHashMap<>();
        card.put("title", embed.title());
        card.put("description", embed.description());
        card.put("author", embed.author());
        card.put("color", embed.colorHex());
        card.put("source", eventName == null ? "system-alert" : eventName);
        realtimeBroadcast.broadcastToChannel(channelId,
                new RealtimeBroadcastPort.RealtimePacket("WEBHOOK_CARD", channelId, card));
    }
}
