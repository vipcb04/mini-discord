package com.collab.workspace.infrastructure.messaging;

import com.collab.shared.config.RabbitMQConfig;
import com.collab.workspace.domain.event.ChannelRoleUpdatedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitEventPublisherAdapter {
    private final RabbitTemplate rabbitTemplate;

    public RabbitEventPublisherAdapter(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(ChannelRoleUpdatedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_COLLAB,
                RabbitMQConfig.RK_CHANNEL_ROLE_UPDATED,
                event
        );
    }
}
