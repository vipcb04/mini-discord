package com.collab.engagement.infrastructure.notification;

import com.collab.engagement.application.PresenceService;
import com.collab.engagement.application.port.NotificationDeliveryPort;
import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.UserPresenceState;
import org.springframework.stereotype.Component;

@Component
public class RealtimeNotificationStrategy implements NotificationRoutingStrategy {
    private final NotificationDeliveryPort deliveryPort;
    private final PresenceService presenceService;

    public RealtimeNotificationStrategy(
            NotificationDeliveryPort deliveryPort,
            PresenceService presenceService) {
        this.deliveryPort = deliveryPort;
        this.presenceService = presenceService;
    }

    @Override
    public boolean supports(UserPresenceState presenceState, boolean viewingSameChannel) {
        return !viewingSameChannel && presenceState.allowsRealtimeToast();
    }

    @Override
    public void dispatch(Long targetUserId, Long channelId, String snippet) {
        deliveryPort.deliver(targetUserId, new NotificationDeliveryPort.Notification(
                "MENTION",
                channelId.toString(),
                null,
                snippet,
                presenceService.getMentionCount(targetUserId),
                0,
                null,
                0,
                0));
    }
}
