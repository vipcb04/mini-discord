package com.collab.engagement.application;

import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.PresenceStatus;
import com.collab.engagement.domain.UserPresenceState;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationRouter {
    private final PresenceService presenceService;
    private final List<NotificationRoutingStrategy> strategies;

    public NotificationRouter(PresenceService presenceService, List<NotificationRoutingStrategy> strategies) {
        this.presenceService = presenceService;
        this.strategies = strategies;
    }

    public void route(Long targetUserId, Long channelId, String snippet) {
        PresenceService.PresenceSnapshot snapshot = presenceService.get(targetUserId);
        UserPresenceState state = snapshot.status();
        boolean viewingSameChannel = state != PresenceStatus.OFFLINE
                && channelId.equals(snapshot.channelId());
        if (viewingSameChannel) {
            return;
        }
        strategies.stream()
                .filter(strategy -> strategy.supports(state, false))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No notification strategy supports " + state.statusName()))
                .dispatch(targetUserId, channelId, snippet);
    }
}
