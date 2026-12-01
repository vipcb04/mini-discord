package com.collab.shared.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Event-Driven Architecture (RabbitMQ) topology with Dead-Letter Queue (DLQ).
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_COLLAB = "collab.events.exchange";
    public static final String EXCHANGE_DLX = "collab.events.dlx";

    public static final String QUEUE_ENGAGEMENT_NOTIF = "collab.engagement.notifications";
    public static final String QUEUE_ENGAGEMENT_DLQ = "collab.engagement.notifications.dlq";
    public static final String QUEUE_WORKSPACE_ACL = "collab.workspace.acl.v2";
    public static final String QUEUE_WORKSPACE_ACL_DLQ = "collab.workspace.acl.dlq";
    public static final String QUEUE_WORKSPACE_AUDIT = "collab.workspace.audit";
    public static final String QUEUE_WORKSPACE_AUDIT_DLQ = "collab.workspace.audit.dlq";

    public static final String RK_MESSAGE_CREATED = "chat.message.created";
    public static final String RK_MENTION_DETECTED = "chat.mention.detected";
    public static final String RK_CHANNEL_ROLE_UPDATED = "workspace.acl.updated";
    public static final String RK_MEMBER_MODERATED = "chat.member.moderated";

    @Bean
    public TopicExchange collabExchange() {
        return new TopicExchange(EXCHANGE_COLLAB, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(EXCHANGE_DLX, true, false);
    }

    @Bean
    public Queue engagementNotificationQueue() {
        return QueueBuilder.durable(QUEUE_ENGAGEMENT_NOTIF)
                .withArgument("x-dead-letter-exchange", EXCHANGE_DLX)
                .withArgument("x-dead-letter-routing-key", "dlq.notifications")
                .build();
    }

    @Bean
    public Queue engagementDeadLetterQueue() {
        return QueueBuilder.durable(QUEUE_ENGAGEMENT_DLQ).build();
    }

    @Bean
    public Queue workspaceAclQueue() {
        return QueueBuilder.durable(QUEUE_WORKSPACE_ACL)
                .withArgument("x-dead-letter-exchange", EXCHANGE_DLX)
                .withArgument("x-dead-letter-routing-key", "dlq.workspace.acl")
                .build();
    }

    @Bean
    public Queue workspaceAclDeadLetterQueue() {
        return QueueBuilder.durable(QUEUE_WORKSPACE_ACL_DLQ).build();
    }

    @Bean
    public Queue workspaceAuditQueue() {
        return QueueBuilder.durable(QUEUE_WORKSPACE_AUDIT)
                .withArgument("x-dead-letter-exchange", EXCHANGE_DLX)
                .withArgument("x-dead-letter-routing-key", "dlq.workspace.audit")
                .build();
    }

    @Bean
    public Queue workspaceAuditDeadLetterQueue() {
        return QueueBuilder.durable(QUEUE_WORKSPACE_AUDIT_DLQ).build();
    }

    @Bean
    public Binding bindMessageCreated() {
        return BindingBuilder.bind(engagementNotificationQueue()).to(collabExchange()).with(RK_MESSAGE_CREATED);
    }

    @Bean
    public Binding bindMentionDetected() {
        return BindingBuilder.bind(engagementNotificationQueue()).to(collabExchange()).with(RK_MENTION_DETECTED);
    }

    @Bean
    public Binding bindMemberModerated() {
        return BindingBuilder.bind(engagementNotificationQueue()).to(collabExchange()).with(RK_MEMBER_MODERATED);
    }

    @Bean
    public Binding bindWorkspaceAcl() {
        return BindingBuilder.bind(workspaceAclQueue()).to(collabExchange()).with(RK_CHANNEL_ROLE_UPDATED);
    }

    @Bean
    public Binding bindWorkspaceAudit() {
        return BindingBuilder.bind(workspaceAuditQueue()).to(collabExchange()).with(RK_MEMBER_MODERATED);
    }

    @Bean
    public Binding bindWorkspaceAclDeadLetter() {
        return BindingBuilder.bind(workspaceAclDeadLetterQueue()).to(deadLetterExchange()).with("dlq.workspace.acl");
    }

    @Bean
    public Binding bindWorkspaceAuditDeadLetter() {
        return BindingBuilder.bind(workspaceAuditDeadLetterQueue()).to(deadLetterExchange()).with("dlq.workspace.audit");
    }

    @Bean
    public Binding bindDlq() {
        return BindingBuilder.bind(engagementDeadLetterQueue()).to(deadLetterExchange()).with("dlq.notifications");
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
