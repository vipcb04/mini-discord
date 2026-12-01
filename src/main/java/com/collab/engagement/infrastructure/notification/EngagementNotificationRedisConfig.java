package com.collab.engagement.infrastructure.notification;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
public class EngagementNotificationRedisConfig {
    @Bean
    public RedisMessageListenerContainer engagementNotificationListenerContainer(
            RedisConnectionFactory connectionFactory,
            EngagementNotificationRedisSubscriber subscriber
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(subscriber, new ChannelTopic("collab:engagement:notifications"));
        return container;
    }
}
