package com.collab.workspace.infrastructure.messaging;

import com.collab.messaging.application.port.RealtimeBroadcastPort;
import com.collab.workspace.application.port.PermissionCache;
import com.collab.workspace.domain.event.ChannelRoleUpdatedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RoleUpdatedListenerTest {

    @Test
    @DisplayName("Cập nhật quyền vô hiệu cache và phát gói tới topic STOMP của server")
    void invalidatesChannelAndRelaysAclEventToServerTopic() {
        PermissionCache cache = mock(PermissionCache.class);
        RealtimeBroadcastPort broadcast = mock(RealtimeBroadcastPort.class);
        SimpMessagingTemplate websocket = mock(SimpMessagingTemplate.class);
        RoleUpdatedListener listener = new RoleUpdatedListener(cache, broadcast, websocket);
        ChannelRoleUpdatedEvent event = new ChannelRoleUpdatedEvent(12L, 34L, Set.of(56L, 78L));

        listener.onRoleUpdated(event);

        verify(cache).invalidateChannel(34L);
        verify(broadcast).broadcastToChannel(eq(34L), argThat(packet ->
                packet.eventType().equals("CHANNEL_ROLE_UPDATED")
                        && packet.payload().get("serverId").equals(12L)
        ));
        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(websocket).convertAndSend(eq("/topic/server.12.acl"), payload.capture());
        assertThat(payload.getValue()).isInstanceOf(Map.class);
        Map<?, ?> eventPayload = (Map<?, ?>) payload.getValue();
        assertThat(eventPayload.get("eventType")).isEqualTo("CHANNEL_ROLE_UPDATED");
        assertThat(eventPayload.get("channelId")).isEqualTo(34L);
    }
}
