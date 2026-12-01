package com.collab.engagement.application;

import com.collab.engagement.domain.UserPresenceState;
import com.collab.engagement.infrastructure.presence.PresenceStateFactory;
import com.collab.workspace.application.WorkspaceQueryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

@Service
public class PresenceService {
    private final StringRedisTemplate redis;
    private final PresenceStateFactory stateFactory;
    private final WorkspaceQueryPort workspaceQuery;
    private final Duration heartbeatTtl;

    public PresenceService(StringRedisTemplate redis, PresenceStateFactory stateFactory,
                           WorkspaceQueryPort workspaceQuery,
                           @Value("${engagement.presence.heartbeat-ttl-seconds:35}") long heartbeatTtlSeconds) {
        this.redis = redis;
        this.stateFactory = stateFactory;
        this.workspaceQuery = workspaceQuery;
        this.heartbeatTtl = Duration.ofSeconds(heartbeatTtlSeconds);
    }

    public record PresenceView(Long userId, String status) {}
    public record MemberPresence(Long userId, String displayName, String status, String activeChannelId) {}
    public record NotificationSummary(
            long mentionCount,
            Map<Long, Long> unreadChannels,
            Map<Long, Long> channelMentions,
            Map<Long, Long> serverMentions
    ) {}

    private static final DefaultRedisScript<Long> CLEAR_CHANNEL_NOTIFICATIONS = new DefaultRedisScript<>(
            """
                    local mentions = tonumber(redis.call('HGET', KEYS[1], ARGV[1]) or '0')
                    if mentions > 0 then
                        redis.call('HDEL', KEYS[1], ARGV[1])
                        local serverCount = tonumber(redis.call('HGET', KEYS[2], ARGV[2]) or '0') - mentions
                        if serverCount > 0 then
                            redis.call('HSET', KEYS[2], ARGV[2], serverCount)
                        else
                            redis.call('HDEL', KEYS[2], ARGV[2])
                        end
                        local total = tonumber(redis.call('GET', KEYS[3]) or '0') - mentions
                        if total > 0 then
                            redis.call('SET', KEYS[3], total)
                            redis.call('EXPIRE', KEYS[3], 2592000)
                        else
                            redis.call('DEL', KEYS[3])
                        end
                    end
                    redis.call('DEL', KEYS[4])
                    return mentions
                    """,
            Long.class
    );

    public PresenceView heartbeat(Long userId, String status) {
        UserPresenceState state = stateFactory.from(status);
        redis.opsForValue().set("presence:user:" + userId, state.statusName(), heartbeatTtl);
        return new PresenceView(userId, state.statusName());
    }

    public PresenceView getPresence(Long userId) {
        String status = redis.opsForValue().get("presence:user:" + userId);
        return new PresenceView(userId, stateFactory.from(status).statusName());
    }

    public UserPresenceState state(Long userId) {
        return stateFactory.from(redis.opsForValue().get("presence:user:" + userId));
    }

    public List<MemberPresence> getServerPresence(Long serverId) {
        return workspaceQuery.getMemberIdsByServerId(serverId).stream()
                .map(userId -> {
                    WorkspaceQueryPort.UserContact contact = workspaceQuery.getUserContact(userId);
                    return new MemberPresence(
                            userId,
                            contact.displayName(),
                            getPresence(userId).status(),
                            redis.opsForValue().get(activeChannelKey(userId)));
                })
                .toList();
    }

    public void setActiveChannel(Long userId, Long channelId) {
        redis.opsForValue().set(activeChannelKey(userId), channelId.toString(), heartbeatTtl);
    }

    public boolean isViewingChannel(Long userId, Long channelId) {
        return channelId.toString().equals(redis.opsForValue().get(activeChannelKey(userId)));
    }

    public long incrementChannelUnread(Long userId, Long channelId) {
        String key = channelUnreadKey(userId, channelId);
        Long count = redis.opsForValue().increment(key);
        redis.expire(key, Duration.ofDays(30));
        return count == null ? 0 : count;
    }

    public void clearChannelUnread(Long userId, Long channelId) {
        Long serverId = workspaceQuery.getChannelInfo(channelId).serverId();
        redis.execute(
                CLEAR_CHANNEL_NOTIFICATIONS,
                List.of(channelMentionsKey(userId), serverMentionsKey(userId),
                        mentionCountKey(userId), channelUnreadKey(userId, channelId)),
                channelId.toString(),
                serverId.toString()
        );
    }

    public long incrementMentionCount(Long userId, Long serverId, Long channelId) {
        String key = mentionCountKey(userId);
        Long count = redis.opsForValue().increment(key);
        redis.expire(key, Duration.ofDays(30));
        HashOperations<String, Object, Object> hashes = redis.opsForHash();
        hashes.increment(serverMentionsKey(userId), serverId.toString(), 1);
        hashes.increment(channelMentionsKey(userId), channelId.toString(), 1);
        redis.expire(serverMentionsKey(userId), Duration.ofDays(30));
        redis.expire(channelMentionsKey(userId), Duration.ofDays(30));
        return count == null ? 0 : count;
    }

    public long getChannelMentionCount(Long userId, Long channelId) {
        return getHashCount(channelMentionsKey(userId), channelId);
    }

    public long getServerMentionCount(Long userId, Long serverId) {
        return getHashCount(serverMentionsKey(userId), serverId);
    }

    public long getMentionCount(Long userId) {
        String count = redis.opsForValue().get(mentionCountKey(userId));
        return count == null ? 0 : Long.parseLong(count);
    }

    public NotificationSummary getNotificationSummary(Long userId) {
        Map<Long, Long> unreadChannels = new HashMap<>();
        Map<Long, Long> channelMentions = new HashMap<>();
        Map<Long, Long> serverMentions = new HashMap<>();
        for (Long serverId : workspaceQuery.getServerIdsByMemberId(userId).stream().distinct().toList()) {
            serverMentions.put(serverId, getServerMentionCount(userId, serverId));
            for (Long channelId : workspaceQuery.getChannelIdsByServerId(serverId)) {
                unreadChannels.put(channelId, getChannelUnreadCount(userId, channelId));
                channelMentions.put(channelId, getChannelMentionCount(userId, channelId));
            }
        }
        return new NotificationSummary(getMentionCount(userId), unreadChannels, channelMentions, serverMentions);
    }

    public long getChannelUnreadCount(Long userId, Long channelId) {
        String count = redis.opsForValue().get(channelUnreadKey(userId, channelId));
        return count == null ? 0 : Long.parseLong(count);
    }

    public void clearMentionCount(Long userId) {
        redis.delete(List.of(
                mentionCountKey(userId),
                channelMentionsKey(userId),
                serverMentionsKey(userId)
        ));
    }

    public void markOffline(Long userId) {
        redis.delete("presence:user:" + userId);
        redis.delete(activeChannelKey(userId));
    }

    private static String activeChannelKey(Long userId) {
        return "presence:user:" + userId + ":active-channel";
    }

    private static String mentionCountKey(Long userId) {
        return "presence:user:" + userId + ":mention-count";
    }

    private static String channelMentionsKey(Long userId) {
        return "presence:user:" + userId + ":channel-mentions";
    }

    private static String serverMentionsKey(Long userId) {
        return "presence:user:" + userId + ":server-mentions";
    }

    private long getHashCount(String key, Long fieldId) {
        Object count = redis.opsForHash().get(key, fieldId.toString());
        return count == null ? 0 : Long.parseLong(count.toString());
    }

    private static String channelUnreadKey(Long userId, Long channelId) {
        return "presence:user:" + userId + ":unread:" + channelId;
    }
}
