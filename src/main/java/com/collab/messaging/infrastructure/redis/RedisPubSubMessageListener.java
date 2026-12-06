package com.collab.messaging.infrastructure.redis;

import com.collab.messaging.application.port.RealtimeBroadcastPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Pattern: BROKER / PUB-SUB BACKPLANE (Subscriber Side)
 * Runs on EVERY backend instance (app-1, app-2).
 * Receives packets from Redis Pub/Sub and forwards them to local STOMP WebSocket clients.
 */
@Component
public class RedisPubSubMessageListener implements MessageListener {

    private static final Logger log = LoggerFactory.getLogger(RedisPubSubMessageListener.class);

    private final ObjectMapper objectMapper;
    private final SimpMessagingTemplate messagingTemplate;

    public RedisPubSubMessageListener(ObjectMapper objectMapper, SimpMessagingTemplate messagingTemplate) {
        this.objectMapper = objectMapper;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String raw = new String(message.getBody(), StandardCharsets.UTF_8);
        try {
            RealtimeBroadcastPort.RealtimePacket packet =
                    objectMapper.readValue(raw, RealtimeBroadcastPort.RealtimePacket.class);
            if (packet.channelId() != null) {
                messagingTemplate.convertAndSend("/topic/channel." + packet.channelId(), packet);
            }
            if ("MESSAGE_CREATED".equals(packet.eventType()) && packet.payload() != null) {
                Object serverIdObj = packet.payload().get("serverId");
                String serverId = serverIdObj != null ? serverIdObj.toString() : null;
                boolean isDm = Boolean.TRUE.equals(packet.payload().get("dm"));
                if (!isDm && serverId != null && !serverId.isBlank() && !"0".equals(serverId)) {
                    messagingTemplate.convertAndSend("/topic/server." + serverId + ".activity", packet);
                }
                if (isDm && packet.payload().get("dmParticipants") instanceof java.util.List<?> participants) {
                    for (Object uid : participants) {
                        if (uid != null) {
                            messagingTemplate.convertAndSend("/topic/user." + uid + ".dm-activity", packet);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to forward Redis Pub/Sub packet to WebSocket clients: {}", e.getMessage());
        }
    }
}
