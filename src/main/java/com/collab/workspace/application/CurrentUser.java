package com.collab.workspace.application;

import java.security.Principal;

/**
 * Authenticated principal shared by REST controllers and WebSocket handshake sessions.
 * WebSocket handlers can read it from the handshake Principal/SimpUser identity.
 */
public record CurrentUser(Long userId) implements Principal {
    @Override
    public String getName() {
        return userId.toString();
    }
}
