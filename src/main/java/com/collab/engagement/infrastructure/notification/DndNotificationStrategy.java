package com.collab.engagement.infrastructure.notification;

import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.UserPresenceState;
import org.springframework.stereotype.Component;

@Component
public class DndNotificationStrategy implements NotificationRoutingStrategy {
    @Override
    public boolean supports(UserPresenceState presenceState, boolean viewingSameChannel) {
        return !presenceState.allowsRealtimeToast() && !presenceState.requiresEmailFallback();
    }

    @Override
    public void dispatch(Long targetUserId, Long channelId, String snippet) {
        // DND is intentionally silent.
    }
}
