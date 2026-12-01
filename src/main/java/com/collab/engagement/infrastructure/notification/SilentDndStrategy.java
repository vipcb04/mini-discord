package com.collab.engagement.infrastructure.notification;

import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.PresenceStatus;
import com.collab.engagement.domain.UserPresenceState;
import org.springframework.stereotype.Component;

@Component
public class SilentDndStrategy implements NotificationRoutingStrategy {
    @Override
    public boolean supports(UserPresenceState state, boolean viewingSameChannel) {
        return state == PresenceStatus.DO_NOT_DISTURB;
    }

    @Override
    public void dispatch(Long targetUserId, Long channelId, String snippet) {
        // DND deliberately has no delivery side effect.
    }
}
