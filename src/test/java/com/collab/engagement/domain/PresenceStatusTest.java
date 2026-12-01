package com.collab.engagement.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresenceStatusTest {
    @Test
    void routesNotificationsAccordingToPresenceState() {
        assertTrue(PresenceStatus.ONLINE.allowsRealtimeToast());
        assertTrue(PresenceStatus.IDLE.allowsRealtimeToast());
        assertFalse(PresenceStatus.DO_NOT_DISTURB.allowsRealtimeToast());
        assertTrue(PresenceStatus.OFFLINE.requiresEmailFallback());
        assertFalse(PresenceStatus.DO_NOT_DISTURB.requiresEmailFallback());
    }
}
