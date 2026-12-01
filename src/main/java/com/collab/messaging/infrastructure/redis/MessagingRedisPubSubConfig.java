package com.collab.messaging.infrastructure.redis;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * Registers Redis Pub/Sub listener container on topic `collab:ws:broadcast`
 * so multi-instance nodes (app-1, app-2) stay synchronized in real time.
 */
@Configuration
public class MessagingRedisPubSubConfig {

    @Bean
    public RedisMessageListenerContainer messagingRedisListenerContainer(
            RedisConnectionFactory connectionFactory,
            RedisPubSubMessageListener listener,
            @Value("${messaging.redis-pubsub.channel-topic:collab:ws:broadcast}") String topic
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(listener, new ChannelTopic(topic));
        return container;
    }
}
