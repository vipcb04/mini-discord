package com.collab.engagement.infrastructure.notification;

import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.PresenceStatus;
import com.collab.engagement.domain.UserPresenceState;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RealtimeToastStrategy implements NotificationRoutingStrategy {
    private static final String NOTIFICATION_TOPIC = "collab:engagement:notifications";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public RealtimeToastStrategy(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(UserPresenceState state, boolean viewingSameChannel) {
        return state instanceof PresenceStatus status
                && (status == PresenceStatus.ONLINE || status == PresenceStatus.IDLE)
                && !viewingSameChannel;
    }

    @Override
    public void dispatch(Long targetUserId, Long channelId, String snippet) {
        try {
            Long subscribers = redis.convertAndSend(NOTIFICATION_TOPIC,
                    objectMapper.writeValueAsString(
                            new MentionNotification(targetUserId, channelId.toString(), snippet, "MENTION")
                    ));
            if (subscribers == null || subscribers == 0) {
                throw new IllegalStateException("No application node is subscribed to the notification backplane.");
            }
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize mention notification.", e);
        }
    }

    public record MentionNotification(Long targetUserId, String channelId, String snippet, String type) {}
}
