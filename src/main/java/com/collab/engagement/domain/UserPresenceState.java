package com.collab.engagement.domain;

/**
 * [GoF STATE PATTERN - Owned by Member 3]
 * Encapsulates user presence states (OnlineState, IdleState, DoNotDisturbState, OfflineState)
 * and their notification eligibility rules.
 */
public interface UserPresenceState {
    String statusName();
    boolean allowsRealtimeToast();
    boolean requiresEmailFallback();

    static UserPresenceState from(String status) {
        return PresenceStatus.valueOf(status);
    }
}
