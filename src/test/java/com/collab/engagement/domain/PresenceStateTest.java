package com.collab.engagement.domain;

import com.collab.engagement.domain.presence.*;
import com.collab.engagement.infrastructure.presence.PresenceStateFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PresenceStateTest {
    @Test
    void dndAndOfflineHaveDifferentNotificationRules() {
        assertFalse(new DoNotDisturbPresence().allowsRealtimeToast());
        assertTrue(new OfflinePresence().requiresEmailFallback());
    }

    @Test
    void factoryNormalizesKnownStates() {
        PresenceStateFactory factory = new PresenceStateFactory();
        assertEquals("DND", factory.from("DO_NOT_DISTURB").statusName());
        assertThrows(IllegalArgumentException.class, () -> factory.from("gone"));
    }
}
