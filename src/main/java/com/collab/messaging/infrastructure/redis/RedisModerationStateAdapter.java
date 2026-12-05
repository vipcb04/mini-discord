package com.collab.messaging.infrastructure.redis;

import com.collab.messaging.application.port.ModerationStatePort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Redis-backed adapter for ephemeral moderation states:
 * - Per-user channel mutes (/mute, /unmute)
 * - Per-channel slowmode interval override (/slowmode)
 * - Per-user slowmode cooldown TTL
 */
@Component
public class RedisModerationStateAdapter implements ModerationStatePort {

    private static final String KEY_MUTE = "collab:messaging:mute:%d:%d";
    private static final String KEY_SLOWMODE_CONFIG = "collab:messaging:slowmode:cfg:%d";
    private static final String KEY_SLOWMODE_PREV = "collab:messaging:slowmode:prev:%d";
    private static final String KEY_SLOWMODE_COOLDOWN = "collab:messaging:slowmode:cd:%d:%d";

    private final StringRedisTemplate redisTemplate;

    public RedisModerationStateAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean isUserMuted(Long channelId, Long userId) {
        Boolean exists = redisTemplate.hasKey(KEY_MUTE.formatted(channelId, userId));
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public void muteUser(Long channelId, Long userId, long durationSeconds) {
        redisTemplate.opsForValue().set(
                KEY_MUTE.formatted(channelId, userId),
                "1",
                Duration.ofSeconds(durationSeconds)
        );
    }

    @Override
    public void unmuteUser(Long channelId, Long userId) {
        redisTemplate.delete(KEY_MUTE.formatted(channelId, userId));
    }

    @Override
    public Integer getChannelSlowmodeOverride(Long channelId) {
        String value = redisTemplate.opsForValue().get(KEY_SLOWMODE_CONFIG.formatted(channelId));
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public void setChannelSlowmodeOverride(Long channelId, int seconds) {
        String key = KEY_SLOWMODE_CONFIG.formatted(channelId);
        if (seconds <= 0) {
            redisTemplate.opsForValue().set(key, "0");
        } else {
            redisTemplate.opsForValue().set(key, String.valueOf(seconds));
        }
    }

    @Override
    public Integer getPreviousChannelSlowmode(Long channelId) {
        String value = redisTemplate.opsForValue().get(KEY_SLOWMODE_PREV.formatted(channelId));
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public void setPreviousChannelSlowmode(Long channelId, int seconds) {
        redisTemplate.opsForValue().set(
                KEY_SLOWMODE_PREV.formatted(channelId),
                String.valueOf(Math.max(0, seconds))
        );
    }

    @Override
    public long checkAndRecordSlowmode(Long channelId, Long userId, int effectiveSlowmodeSeconds) {
        if (effectiveSlowmodeSeconds <= 0) {
            return 0L;
        }
        String key = KEY_SLOWMODE_COOLDOWN.formatted(channelId, userId);
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                key,
                "1",
                Duration.ofSeconds(effectiveSlowmodeSeconds)
        );
        if (Boolean.TRUE.equals(acquired)) {
            return 0L;
        }
        Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        return (ttl == null || ttl <= 0) ? 1L : ttl;
    }
}
