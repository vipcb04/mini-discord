package com.collab.engagement.domain.presence;

import com.collab.engagement.domain.UserPresenceState;

public record OfflinePresence() implements UserPresenceState {
    @Override public String statusName() { return "OFFLINE"; }
    @Override public boolean allowsRealtimeToast() { return false; }
    @Override public boolean requiresEmailFallback() { return true; }
}
