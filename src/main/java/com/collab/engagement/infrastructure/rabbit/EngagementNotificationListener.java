package com.collab.engagement.infrastructure.rabbit;

import com.collab.engagement.application.NotificationRoutingService;
import com.collab.shared.config.RabbitMQConfig;
import com.collab.shared.event.CollabEvents;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class EngagementNotificationListener {
    private final NotificationRoutingService routingService;
    private final ObjectMapper objectMapper;

    public EngagementNotificationListener(NotificationRoutingService routingService, ObjectMapper objectMapper) {
        this.routingService = routingService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_ENGAGEMENT_NOTIF)
    public void handle(Object event) {
        if (event instanceof CollabEvents.MessageCreatedEvent message) {
            routingService.onMessageCreated(
                    message.senderId(), message.messageId(), message.channelId(), message.content());
        } else if (event instanceof CollabEvents.MentionDetectedEvent mention) {
            routingService.onMentionDetected(
                    mention.messageId(), mention.channelId(), mention.targetUserIds(), mention.snippet());
        } else if (event instanceof CollabEvents.MemberModeratedEvent moderated) {
            routingService.onMemberModerated(moderated.targetUserId(), moderated.action());
        } else if (event instanceof Map<?, ?> payload) {
            handleMap(payload);
        }
    }

    private void handleMap(Map<?, ?> payload) {
        if (payload.containsKey("targetUserIds")) {
            CollabEvents.MentionDetectedEvent mention =
                    objectMapper.convertValue(payload, CollabEvents.MentionDetectedEvent.class);
            routingService.onMentionDetected(
                    mention.messageId(), mention.channelId(), mention.targetUserIds(), mention.snippet());
        } else if (payload.containsKey("content") && payload.containsKey("senderId")) {
            CollabEvents.MessageCreatedEvent message =
                    objectMapper.convertValue(payload, CollabEvents.MessageCreatedEvent.class);
            routingService.onMessageCreated(
                    message.senderId(), message.messageId(), message.channelId(), message.content());
        } else if (payload.containsKey("action") && payload.containsKey("targetUserId")) {
            CollabEvents.MemberModeratedEvent moderated =
                    objectMapper.convertValue(payload, CollabEvents.MemberModeratedEvent.class);
            routingService.onMemberModerated(moderated.targetUserId(), moderated.action());
        }
    }
}
