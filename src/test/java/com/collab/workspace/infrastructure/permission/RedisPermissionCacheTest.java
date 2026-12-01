package com.collab.workspace.infrastructure.permission;

import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
class RedisPermissionCacheTest {
    @Container
    private static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @Test
    @DisplayName("Redis giữ mask trong 10 phút và SCAN xóa theo channel/role")
    void storesTtlAndInvalidatesByChannelAndRoles() {
        LettuceConnectionFactory connectionFactory =
                new LettuceConnectionFactory(REDIS.getHost(), REDIS.getMappedPort(6379));
        connectionFactory.afterPropertiesSet();
        try {
            StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
            template.afterPropertiesSet();
            RedisPermissionCache cache = new RedisPermissionCache(template, new FakeChannels());
            cache.put(11L, 101L, 3L);
            cache.put(12L, 101L, 5L);
            cache.put(13L, 102L, 7L);
            cache.put(14L, 201L, 9L);

            Long remainingTtl = template.getExpire("perm:101:11", TimeUnit.SECONDS);
            assertThat(remainingTtl).isBetween(1L, 600L);

            cache.invalidateChannel(101L);
            assertThat(cache.get(11L, 101L)).isEmpty();
            assertThat(cache.get(12L, 101L)).isEmpty();
            assertThat(cache.get(13L, 102L).getAsLong()).isEqualTo(7L);

            cache.invalidateRoles(1L, Set.of(501L));
            assertThat(cache.get(13L, 102L)).isEmpty();
            assertThat(cache.get(14L, 201L).getAsLong()).isEqualTo(9L);
        } finally {
            connectionFactory.destroy();
        }
    }

    private static final class FakeChannels implements ChannelRepositoryPort {
        @Override
        public ChannelData save(ChannelData channel) {
            return channel;
        }

        @Override
        public Optional<ChannelData> findById(Long channelId) {
            return Optional.empty();
        }

        @Override
        public List<ChannelData> findByServerId(Long serverId) {
            if (serverId == 1L) {
                return List.of(channel(101L), channel(102L));
            }
            return List.of(channel(201L));
        }

        private static ChannelData channel(Long channelId) {
            return new ChannelData(
                    channelId,
                    1L,
                    null,
                    "channel-" + channelId,
                    ChannelType.TEXT,
                    0,
                    false,
                    0,
                    PermissionOverwrite.EMPTY
            );
        }
    }
}
