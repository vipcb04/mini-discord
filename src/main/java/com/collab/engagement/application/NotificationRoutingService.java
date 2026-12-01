package com.collab.engagement.application;

import com.collab.engagement.application.port.NotificationDeliveryPort;
import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.UserPresenceState;
import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.PermissionQueryPort;
import com.collab.workspace.application.WorkspaceQueryPort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationRoutingService {
    private final PresenceService presenceService;
    private final WorkspaceQueryPort workspaceQuery;
    private final PermissionQueryPort permissionQuery;
    private final NotificationDeliveryPort deliveryPort;
    private final List<NotificationRoutingStrategy> strategies;

    public NotificationRoutingService(PresenceService presenceService,
                                      WorkspaceQueryPort workspaceQuery,
                                      PermissionQueryPort permissionQuery,
                                      NotificationDeliveryPort deliveryPort,
                                      List<NotificationRoutingStrategy> strategies) {
        this.presenceService = presenceService;
        this.workspaceQuery = workspaceQuery;
        this.permissionQuery = permissionQuery;
        this.deliveryPort = deliveryPort;
        this.strategies = strategies;
    }

    public void onMessageCreated(Long senderId, Long messageId, Long channelId, String content) {
        Long serverId = workspaceQuery.getChannelInfo(channelId).serverId();
        for (Long userId : workspaceQuery.getMemberIdsByServerId(serverId)) {
            if (userId.equals(senderId)
                    || !permissionQuery.hasPermission(userId, channelId, PermissionBit.VIEW_CHANNEL)
                    || presenceService.isViewingChannel(userId, channelId)) continue;
            long unread = presenceService.incrementChannelUnread(userId, channelId);
            deliveryPort.deliver(userId, new NotificationDeliveryPort.Notification(
                    "CHANNEL_UNREAD",
                    channelId.toString(),
                    messageId.toString(),
                    content,
                    presenceService.getMentionCount(userId),
                    unread,
                    serverId.toString(),
                    presenceService.getServerMentionCount(userId, serverId),
                    presenceService.getChannelMentionCount(userId, channelId)));
        }
    }

    public void onMentionDetected(Long messageId, Long channelId, List<Long> targetUserIds, String snippet) {
        Long serverId = workspaceQuery.getChannelInfo(channelId).serverId();
        for (Long targetUserId : targetUserIds) {
            if (!workspaceQuery.isServerMember(serverId, targetUserId)
                    || !permissionQuery.hasPermission(targetUserId, channelId, PermissionBit.VIEW_CHANNEL)) continue;
            boolean viewingSameChannel = presenceService.isViewingChannel(targetUserId, channelId);
            long mentionCount = presenceService.incrementMentionCount(targetUserId, serverId, channelId);
            deliveryPort.deliver(targetUserId, new NotificationDeliveryPort.Notification(
                    "MENTION_COUNT",
                    channelId.toString(),
                    messageId.toString(),
                    snippet,
                    mentionCount,
                    0,
                    serverId.toString(),
                    presenceService.getServerMentionCount(targetUserId, serverId),
                    presenceService.getChannelMentionCount(targetUserId, channelId)));
            if (viewingSameChannel) continue;
            route(targetUserId, channelId, snippet);
        }
    }

    public void onMemberModerated(Long targetUserId, String action) {
        deliveryPort.deliver(targetUserId, new NotificationDeliveryPort.Notification(
                "MODERATION",
                null,
                null,
                "Bạn đã bị " + action + " trong kênh này.",
                presenceService.getMentionCount(targetUserId),
                0,
                null,
                0,
                0));
    }

    private void route(Long targetUserId, Long channelId, String snippet) {
        UserPresenceState state = presenceService.state(targetUserId);
        for (NotificationRoutingStrategy strategy : strategies) {
            if (strategy.supports(state, false)) {
                strategy.dispatch(targetUserId, channelId, snippet);
                return;
            }
        }
    }
}
