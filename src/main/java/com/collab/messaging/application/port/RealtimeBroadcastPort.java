package com.collab.messaging.application.port;

import java.util.Map;

/**
 * [PUBLIC PORT - Owned by Member 2]
 * Broadcasts real-time events across ALL backend instances (app-1, app-2) via Redis Pub/Sub Backplane.
 */
public interface RealtimeBroadcastPort {

    void broadcastToChannel(Long channelId, RealtimePacket packet);

    record RealtimePacket(
            String eventType,
            Long channelId,
            Map<String, Object> payload
    ) {}
}
