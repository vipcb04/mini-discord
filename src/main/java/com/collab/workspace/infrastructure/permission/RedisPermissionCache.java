package com.collab.workspace.infrastructure.permission;

import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.PermissionCache;
import com.collab.workspace.domain.channel.ChannelData;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.Set;

@Component
public class RedisPermissionCache implements PermissionCache {
    private static final Duration TTL = Duration.ofMinutes(10);
    private static final int SCAN_COUNT = 500;

    private final StringRedisTemplate redis;
    private final ChannelRepositoryPort channels;

    public RedisPermissionCache(StringRedisTemplate redis, ChannelRepositoryPort channels) {
        this.redis = Objects.requireNonNull(redis);
        this.channels = Objects.requireNonNull(channels);
    }

    @Override
    public OptionalLong get(Long userId, Long channelId) {
        String cachedMask = redis.opsForValue().get(key(userId, channelId));
        return cachedMask == null ? OptionalLong.empty() : OptionalLong.of(Long.parseLong(cachedMask));
    }

    @Override
    public void put(Long userId, Long channelId, long mask) {
        redis.opsForValue().set(key(userId, channelId), Long.toString(mask), TTL);
    }

    @Override
    public void invalidateChannel(Long channelId) {
        deleteByPattern("perm:" + channelId + ":*");
    }

    @Override
    public void invalidateRoles(Long serverId, Set<Long> roleIds) {
        if (roleIds.isEmpty()) {
            return;
        }
        // Cached masks aggregate all assigned roles, so a role change affects each channel in the server.
        channels.findByServerId(serverId).stream()
                .map(ChannelData::id)
                .forEach(this::invalidateChannel);
    }

    private void deleteByPattern(String pattern) {
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(SCAN_COUNT).build();
        Set<String> keys = new LinkedHashSet<>();
        Cursor<byte[]> cursor = redis.execute((RedisConnection connection) -> connection.scan(options));
        if (cursor == null) {
            throw new IllegalStateException("Redis SCAN returned no cursor");
        }
        try (cursor) {
            while (cursor.hasNext()) {
                keys.add(new String(cursor.next(), StandardCharsets.UTF_8));
            }
        }
        if (!keys.isEmpty()) {
            List<String> batches = new ArrayList<>(keys);
            for (int start = 0; start < batches.size(); start += SCAN_COUNT) {
                redis.delete(batches.subList(start, Math.min(start + SCAN_COUNT, batches.size())));
            }
        }
    }

    private static String key(Long userId, Long channelId) {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(channelId, "channelId must not be null");
        return "perm:" + channelId + ":" + userId;
    }
}
