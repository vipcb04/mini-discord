package com.collab.engagement.application;

import com.collab.engagement.infrastructure.presence.PresenceStateFactory;
import com.collab.workspace.application.WorkspaceQueryPort;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class PresenceServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void notificationSummaryIncludesUnreadChannelsAndMentionCounts() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        HashOperations<String, Object, Object> hashes = mock(HashOperations.class);
        WorkspaceQueryPort workspaceQuery = mock(WorkspaceQueryPort.class);
        when(redis.opsForValue()).thenReturn(values);
        when(redis.opsForHash()).thenReturn(hashes);
        when(workspaceQuery.getServerIdsByMemberId(7L)).thenReturn(List.of(10L, 20L));
        when(workspaceQuery.getChannelIdsByServerId(10L)).thenReturn(List.of(101L, 102L));
        when(workspaceQuery.getChannelIdsByServerId(20L)).thenReturn(List.of(201L));
        when(values.get("presence:user:7:mention-count")).thenReturn("6");
        when(values.get("presence:user:7:unread:101")).thenReturn("3");
        when(values.get("presence:user:7:unread:102")).thenReturn("1");
        when(values.get("presence:user:7:unread:201")).thenReturn("4");
        when(hashes.get("presence:user:7:channel-mentions", "101")).thenReturn("1");
        when(hashes.get("presence:user:7:channel-mentions", "102")).thenReturn("1");
        when(hashes.get("presence:user:7:channel-mentions", "201")).thenReturn("4");
        when(hashes.get("presence:user:7:server-mentions", "10")).thenReturn("2");
        when(hashes.get("presence:user:7:server-mentions", "20")).thenReturn("4");

        PresenceService service = new PresenceService(
                redis,
                new PresenceStateFactory(),
                workspaceQuery,
                35
        );

        PresenceService.NotificationSummary summary = service.getNotificationSummary(7L);

        assertThat(summary.mentionCount()).isEqualTo(6);
        assertThat(summary.unreadChannels()).containsEntry(101L, 3L).containsEntry(102L, 1L).containsEntry(201L, 4L);
        assertThat(summary.channelMentions()).containsEntry(101L, 1L).containsEntry(102L, 1L).containsEntry(201L, 4L);
        assertThat(summary.serverMentions()).containsEntry(10L, 2L).containsEntry(20L, 4L);
    }
}
