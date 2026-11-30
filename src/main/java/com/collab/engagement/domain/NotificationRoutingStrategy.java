package com.collab.engagement.domain;

/**
 * [GoF STRATEGY PATTERN - Owned by Member 3]
 * Selects delivery mechanism for @mention notifications (RealtimeToast, SilentDnd, OfflineEmail).
 */
public interface NotificationRoutingStrategy {
    boolean supports(UserPresenceState presenceState, boolean viewingSameChannel);
    void dispatch(Long targetUserId, Long channelId, String snippet);
}
