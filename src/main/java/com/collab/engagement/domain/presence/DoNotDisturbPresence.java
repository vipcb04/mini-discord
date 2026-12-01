package com.collab.engagement.domain.presence;

import com.collab.engagement.domain.UserPresenceState;

public record DoNotDisturbPresence() implements UserPresenceState {
    @Override public String statusName() { return "DND"; }
    @Override public boolean allowsRealtimeToast() { return false; }
    @Override public boolean requiresEmailFallback() { return false; }
}
