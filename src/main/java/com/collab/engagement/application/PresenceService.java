package com.collab.engagement.application;

import com.collab.engagement.domain.PresenceStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@Service
public class PresenceService {
    private static final String PRESENCE_KEY_PREFIX = "engagement:presence:user:";
    private static final String USERS_KEY = "engagement:presence:users";

    private final StringRedisTemplate redis;
    private final Duration ttl;

    public PresenceService(
            StringRedisTemplate redis,
            @Value("${engagement.presence.heartbeat-ttl-seconds:35}") long ttlSeconds
    ) {
        if (ttlSeconds < 20) {
            throw new IllegalArgumentException("Presence TTL must be at least one heartbeat interval.");
        }
        this.redis = redis;
        this.ttl = Duration.ofSeconds(ttlSeconds);
    }

    public void heartbeat(Long userId, PresenceStatus status, Long channelId) {
        if (status == PresenceStatus.OFFLINE) {
            channelId = null;
        }
        String value = status.name() + "|" + (channelId == null ? "" : channelId);
        redis.opsForValue().set(PRESENCE_KEY_PREFIX + userId, value, ttl);
        redis.opsForSet().add(USERS_KEY, userId.toString());
    }

    public PresenceSnapshot get(Long userId) {
        return parse(userId, redis.opsForValue().get(PRESENCE_KEY_PREFIX + userId));
    }

    public List<PresenceSnapshot> listKnownUsers() {
        Set<String> userIds = redis.opsForSet().members(USERS_KEY);
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        return userIds.stream()
                .map(Long::valueOf)
                .map(this::get)
                .toList();
    }

    private PresenceSnapshot parse(Long userId, String value) {
        if (value == null) {
            return new PresenceSnapshot(userId, PresenceStatus.OFFLINE, null);
        }
        String[] parts = value.split("\\|", -1);
        PresenceStatus status = PresenceStatus.valueOf(parts[0]);
        Long channelId = parts.length > 1 && !parts[1].isBlank() ? Long.valueOf(parts[1]) : null;
        return new PresenceSnapshot(userId, status, channelId);
    }

    public record PresenceSnapshot(Long userId, PresenceStatus status, Long channelId) {}
}
