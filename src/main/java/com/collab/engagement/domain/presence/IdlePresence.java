package com.collab.engagement.domain.presence;

import com.collab.engagement.domain.UserPresenceState;

public record IdlePresence() implements UserPresenceState {
    @Override public String statusName() { return "IDLE"; }
    @Override public boolean allowsRealtimeToast() { return true; }
    @Override public boolean requiresEmailFallback() { return false; }
}
