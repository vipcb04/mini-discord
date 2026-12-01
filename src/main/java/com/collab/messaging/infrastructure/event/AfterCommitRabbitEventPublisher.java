package com.collab.messaging.infrastructure.event;

import com.collab.messaging.application.port.MessagingEventPublisherPort;
import com.collab.shared.config.RabbitMQConfig;
import com.collab.shared.event.CollabEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Pattern: EVENT-DRIVEN ARCHITECTURE (EDA)
 * Bridges Spring AFTER_COMMIT transaction events to RabbitMQ Exchange
 * so downstream consumers (Member 3 Notifications/Email, Member 1 Audit) never see rolled-back data.
 */
@Component
public class AfterCommitRabbitEventPublisher implements MessagingEventPublisherPort {

    private static final Logger log = LoggerFactory.getLogger(AfterCommitRabbitEventPublisher.class);

    private final ApplicationEventPublisher springEvents;
    private final RabbitTemplate rabbitTemplate;

    public AfterCommitRabbitEventPublisher(ApplicationEventPublisher springEvents, RabbitTemplate rabbitTemplate) {
        this.springEvents = springEvents;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publishMessageCreated(CollabEvents.MessageCreatedEvent event) {
        springEvents.publishEvent(event);
    }

    @Override
    public void publishMentionDetected(CollabEvents.MentionDetectedEvent event) {
        springEvents.publishEvent(event);
    }

    @Override
    public void publishMemberModerated(CollabEvents.MemberModeratedEvent event) {
        springEvents.publishEvent(event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onMessageCreated(CollabEvents.MessageCreatedEvent event) {
        sendSafely(RabbitMQConfig.RK_MESSAGE_CREATED, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onMentionDetected(CollabEvents.MentionDetectedEvent event) {
        sendSafely(RabbitMQConfig.RK_MENTION_DETECTED, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onMemberModerated(CollabEvents.MemberModeratedEvent event) {
        sendSafely(RabbitMQConfig.RK_MEMBER_MODERATED, event);
    }

    private void sendSafely(String routingKey, Object payload) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_COLLAB, routingKey, payload);
        } catch (Exception e) {
            log.warn("RabbitMQ publish failed for routingKey={}: {}", routingKey, e.getMessage());
        }
    }
}
