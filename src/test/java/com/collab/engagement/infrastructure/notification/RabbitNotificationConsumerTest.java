package com.collab.engagement.infrastructure.notification;

import com.collab.engagement.application.NotificationRouter;
import com.collab.shared.config.RabbitMQConfig;
import com.collab.shared.event.CollabEvents;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;

class RabbitNotificationConsumerTest {
    @Test
    void routesMentionEventsFromRawRabbitMessages() throws Exception {
        NotificationRouter router = mock(NotificationRouter.class);
        var objectMapper = JsonMapper.builder().findAndAddModules().build();
        var consumer = new RabbitNotificationConsumer(router, objectMapper);
        var event = new CollabEvents.MentionDetectedEvent(
                100L,
                200L,
                300L,
                List.of(253467926105952256L, 400L),
                "hello",
                Instant.parse("2026-12-01T10:00:00Z")
        );
        var properties = new MessageProperties();
        properties.setReceivedRoutingKey(RabbitMQConfig.RK_MENTION_DETECTED);
        var message = new Message(objectMapper.writeValueAsBytes(event), properties);

        consumer.consume(message);

        verify(router).route(253467926105952256L, 200L, "hello");
        verify(router).route(400L, 200L, "hello");
    }

    @Test
    void ignoresOtherEventsOnTheSharedNotificationQueue() throws Exception {
        NotificationRouter router = mock(NotificationRouter.class);
        var consumer = new RabbitNotificationConsumer(router, JsonMapper.builder().findAndAddModules().build());
        var properties = new MessageProperties();
        properties.setReceivedRoutingKey(RabbitMQConfig.RK_MESSAGE_CREATED);
        var message = new Message(new byte[0], properties);

        consumer.consume(message);

        verifyNoInteractions(router);
    }
}
