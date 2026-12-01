package com.collab.workspace.infrastructure.messaging;

import com.collab.shared.kernel.DomainEvent;
import com.collab.workspace.application.port.EventPublisherPort;
import com.collab.workspace.domain.event.ChannelRoleUpdatedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SpringEventBridge implements EventPublisherPort {
    private final ApplicationEventPublisher applicationEvents;
    private final RabbitEventPublisherAdapter rabbitEvents;

    public SpringEventBridge(
            ApplicationEventPublisher applicationEvents,
            RabbitEventPublisherAdapter rabbitEvents
    ) {
        this.applicationEvents = applicationEvents;
        this.rabbitEvents = rabbitEvents;
    }

    @Override
    public void publish(DomainEvent event) {
        applicationEvents.publishEvent(event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishAfterCommit(ChannelRoleUpdatedEvent event) {
        rabbitEvents.publish(event);
    }
}
