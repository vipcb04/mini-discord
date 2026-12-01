package com.collab.engagement.infrastructure.presence;

import com.collab.engagement.domain.UserPresenceState;
import com.collab.engagement.domain.presence.DoNotDisturbPresence;
import com.collab.engagement.domain.presence.IdlePresence;
import com.collab.engagement.domain.presence.OfflinePresence;
import com.collab.engagement.domain.presence.OnlinePresence;
import org.springframework.stereotype.Component;

@Component
public class PresenceStateFactory {
    public UserPresenceState from(String status) {
        if (status == null) return new OfflinePresence();
        return switch (status.toUpperCase()) {
            case "ONLINE" -> new OnlinePresence();
            case "IDLE" -> new IdlePresence();
            case "DND", "DO_NOT_DISTURB" -> new DoNotDisturbPresence();
            case "OFFLINE" -> new OfflinePresence();
            default -> throw new IllegalArgumentException("Unsupported presence status: " + status);
        };
    }
}
