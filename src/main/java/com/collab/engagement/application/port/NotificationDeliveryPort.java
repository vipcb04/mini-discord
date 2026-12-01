package com.collab.engagement.application.port;

public interface NotificationDeliveryPort {
    void deliver(Long userId, Notification notification);

    record Notification(
            String type,
            String channelId,
            String messageId,
            String snippet,
            long mentionCount,
            long unreadCount,
            String serverId,
            long serverMentionCount,
            long channelMentionCount
    ) {}
}
