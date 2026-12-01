package com.collab.engagement.infrastructure.notification;

import com.collab.engagement.application.NotificationRouter;
import com.collab.shared.config.RabbitMQConfig;
import com.collab.shared.event.CollabEvents;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class RabbitNotificationConsumer {
    private final NotificationRouter notificationRouter;
    private final ObjectMapper objectMapper;

    public RabbitNotificationConsumer(NotificationRouter notificationRouter, ObjectMapper objectMapper) {
        this.notificationRouter = notificationRouter;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(
            queues = "collab.engagement.notifications",
            containerFactory = "engagementListenerContainerFactory"
    )
    public void consume(Message message) {
        if (!RabbitMQConfig.RK_MENTION_DETECTED.equals(message.getMessageProperties().getReceivedRoutingKey())) {
            return;
        }
        CollabEvents.MentionDetectedEvent mention;
        try {
            mention = objectMapper.readValue(message.getBody(), CollabEvents.MentionDetectedEvent.class);
        } catch (IOException e) {
            throw new IllegalStateException("Could not deserialize mention notification event.", e);
        }
        for (Long targetUserId : mention.targetUserIds()) {
            notificationRouter.route(targetUserId, mention.channelId(), mention.snippet());
        }
    }
}
