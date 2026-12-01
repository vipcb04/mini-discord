package com.collab.workspace.infrastructure.messaging;

import com.collab.workspace.domain.event.ChannelRoleUpdatedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class SpringEventBridgeTest {
    private static final ChannelRoleUpdatedEvent EVENT =
            new ChannelRoleUpdatedEvent(1L, 2L, Set.of(3L));

    @Test
    @DisplayName("Sự kiện chỉ đẩy Rabbit đúng một lần sau commit và không đẩy khi rollback")
    void publishesOnlyOnceAfterCommitAndNeverAfterRollback() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(BridgeTestConfiguration.class)) {
            SpringEventBridge bridge = context.getBean(SpringEventBridge.class);
            RabbitEventPublisherAdapter rabbit = context.getBean(RabbitEventPublisherAdapter.class);
            TransactionTemplate transaction = new TransactionTemplate(
                    context.getBean(PlatformTransactionManager.class)
            );

            transaction.executeWithoutResult(status -> {
                bridge.publish(EVENT);
                verifyNoInteractions(rabbit);
            });
            verify(rabbit).publish(EVENT);

            reset(rabbit);
            transaction.executeWithoutResult(status -> {
                bridge.publish(EVENT);
                status.setRollbackOnly();
            });
            verifyNoInteractions(rabbit);
        }
    }

    @Configuration
    @EnableTransactionManagement
    static class BridgeTestConfiguration {
        @Bean
        PlatformTransactionManager transactionManager() {
            return new TestTransactionManager();
        }

        @Bean
        RabbitEventPublisherAdapter rabbitEventPublisherAdapter() {
            return mock(RabbitEventPublisherAdapter.class);
        }

        @Bean
        SpringEventBridge springEventBridge(
                ApplicationEventPublisher applicationEvents,
                RabbitEventPublisherAdapter rabbitEvents
        ) {
            return new SpringEventBridge(applicationEvents, rabbitEvents);
        }
    }

    private static final class TestTransactionManager extends AbstractPlatformTransactionManager {
        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
        }
    }
}
