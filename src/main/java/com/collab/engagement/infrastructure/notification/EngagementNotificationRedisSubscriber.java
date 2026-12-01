package com.collab.engagement.infrastructure.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class EngagementNotificationRedisSubscriber implements MessageListener {
    private final ObjectMapper objectMapper;
    private final SimpMessagingTemplate websocket;
    private final SimpUserRegistry users;

    public EngagementNotificationRedisSubscriber(
            ObjectMapper objectMapper,
            SimpMessagingTemplate websocket,
            SimpUserRegistry users
    ) {
        this.objectMapper = objectMapper;
        this.websocket = websocket;
        this.users = users;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            RealtimeToastStrategy.MentionNotification notification = objectMapper.readValue(
                    message.getBody(),
                    RealtimeToastStrategy.MentionNotification.class
            );
            String userId = notification.targetUserId().toString();
            if (users.getUser(userId) != null) {
                websocket.convertAndSendToUser(userId, "/queue/notifications", notification);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read mention notification from Redis.", e);
        }
    }
}
