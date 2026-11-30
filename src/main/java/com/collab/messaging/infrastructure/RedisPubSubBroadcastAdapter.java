package com.collab.messaging.infrastructure;

import com.collab.messaging.application.port.RealtimeBroadcastPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * [BROKER / REDIS PUB-SUB BACKPLANE - Starter for Member 2]
 * Publishes real-time packets to Redis so every node (app-1, app-2) forwards to its local WebSocket clients.
 */
@Component
public class RedisPubSubBroadcastAdapter implements RealtimeBroadcastPort {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public RedisPubSubBroadcastAdapter(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${messaging.redis-pubsub.channel-topic:collab:ws:broadcast}") String topic
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @Override
    public void broadcastToChannel(Long channelId, RealtimePacket packet) {
        try {
            String json = objectMapper.writeValueAsString(packet);
            redisTemplate.convertAndSend(topic, json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize realtime packet", e);
        }
    }
}
