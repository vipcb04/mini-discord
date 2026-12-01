package com.collab.workspace.infrastructure.messaging;

import com.collab.messaging.application.port.RealtimeBroadcastPort;
import com.collab.workspace.application.port.PermissionCache;
import com.collab.workspace.domain.event.ChannelRoleUpdatedEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

import static com.collab.shared.config.RabbitMQConfig.QUEUE_WORKSPACE_ACL;

@Component
public class RoleUpdatedListener {
    private final PermissionCache permissionCache;
    private final RealtimeBroadcastPort realtimeBroadcast;
    private final SimpMessagingTemplate websocket;

    public RoleUpdatedListener(
            PermissionCache permissionCache,
            RealtimeBroadcastPort realtimeBroadcast,
            SimpMessagingTemplate websocket
    ) {
        this.permissionCache = permissionCache;
        this.realtimeBroadcast = realtimeBroadcast;
        this.websocket = websocket;
    }

    @RabbitListener(queues = QUEUE_WORKSPACE_ACL)
    public void onRoleUpdated(ChannelRoleUpdatedEvent event) {
        permissionCache.invalidateChannel(event.channelId());
        Map<String, Object> payload = Map.of(
                "serverId", event.serverId(),
                "channelId", event.channelId(),
                "affectedRoles", event.affectedRoles().stream().sorted().toList()
        );
        realtimeBroadcast.broadcastToChannel(
                event.channelId(),
                new RealtimeBroadcastPort.RealtimePacket(
                        "CHANNEL_ROLE_UPDATED",
                        event.channelId(),
                        payload
                )
        );
        websocket.convertAndSend("/topic/server." + event.serverId() + ".acl", Map.of(
                "eventType", "CHANNEL_ROLE_UPDATED",
                "serverId", event.serverId(),
                "channelId", event.channelId(),
                "affectedRoles", event.affectedRoles().stream().sorted().toList()
        ));
    }
}
