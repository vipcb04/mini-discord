package com.collab.messaging.application.port;

import com.collab.shared.event.CollabEvents;

/**
 * Outbound port for publishing Messaging domain events after DB transaction commit (RabbitMQ).
 */
public interface MessagingEventPublisherPort {
    void publishMessageCreated(CollabEvents.MessageCreatedEvent event);
    void publishMentionDetected(CollabEvents.MentionDetectedEvent event);
    void publishMemberModerated(CollabEvents.MemberModeratedEvent event);
}
