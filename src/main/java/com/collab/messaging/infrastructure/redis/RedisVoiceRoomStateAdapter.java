package com.collab.messaging.infrastructure.redis;

import com.collab.messaging.application.port.VoiceRoomStatePort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Redis Hash-backed adapter for ephemeral Voice Channel participant lists.
 * Key: collab:messaging:voice:room:{channelId}
 * Field: userId
 * Value: muted(0|1)|deafened(0|1)|displayName
 */
@Component
public class RedisVoiceRoomStateAdapter implements VoiceRoomStatePort {

    private static final String KEY_VOICE_ROOM = "collab:messaging:voice:room:%d";
    private static final Duration ROOM_TTL = Duration.ofHours(6);

    private final StringRedisTemplate redisTemplate;

    public RedisVoiceRoomStateAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<VoiceParticipant> join(Long channelId, Long userId, String displayName) {
        String key = KEY_VOICE_ROOM.formatted(channelId);
        String safeName = sanitize(displayName, userId);
        redisTemplate.opsForHash().put(key, userId.toString(), "0|0|" + safeName);
        redisTemplate.expire(key, ROOM_TTL);
        return getParticipants(channelId);
    }

    @Override
    public List<VoiceParticipant> leave(Long channelId, Long userId) {
        String key = KEY_VOICE_ROOM.formatted(channelId);
        redisTemplate.opsForHash().delete(key, userId.toString());
        return getParticipants(channelId);
    }

    @Override
    public List<VoiceParticipant> updateAudioState(Long channelId, Long userId, boolean muted, boolean deafened) {
        String key = KEY_VOICE_ROOM.formatted(channelId);
        Object existingObj = redisTemplate.opsForHash().get(key, userId.toString());
        if (existingObj == null) {
            return getParticipants(channelId);
        }
        VoiceParticipant current = decode(userId.toString(), existingObj.toString());
        String encoded = (muted ? "1" : "0") + "|" + (deafened ? "1" : "0") + "|" + current.displayName();
        redisTemplate.opsForHash().put(key, userId.toString(), encoded);
        redisTemplate.expire(key, ROOM_TTL);
        return getParticipants(channelId);
    }

    @Override
    public List<VoiceParticipant> getParticipants(Long channelId) {
        String key = KEY_VOICE_ROOM.formatted(channelId);
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(key);
        if (entries.isEmpty()) {
            return List.of();
        }
        List<VoiceParticipant> list = new ArrayList<>(entries.size());
        for (Map.Entry<Object, Object> entry : entries.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                list.add(decode(entry.getKey().toString(), entry.getValue().toString()));
            }
        }
        list.sort(Comparator.comparing(VoiceParticipant::displayName, String.CASE_INSENSITIVE_ORDER));
        return List.copyOf(list);
    }

    private VoiceParticipant decode(String userId, String raw) {
        String[] parts = raw.split("\\|", 3);
        if (parts.length < 3) {
            return new VoiceParticipant(userId, "User #" + userId, false, false);
        }
        return new VoiceParticipant(
                userId,
                parts[2],
                "1".equals(parts[0]),
                "1".equals(parts[1])
        );
    }

    private String sanitize(String displayName, Long userId) {
        if (displayName == null || displayName.isBlank()) {
            return "User #" + userId;
        }
        return displayName.replace("|", " ").trim();
    }
}
