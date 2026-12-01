package com.collab.engagement.domain.presence;

import com.collab.engagement.domain.UserPresenceState;

public record OnlinePresence() implements UserPresenceState {
    @Override public String statusName() { return "ONLINE"; }
    @Override public boolean allowsRealtimeToast() { return true; }
    @Override public boolean requiresEmailFallback() { return false; }
}
