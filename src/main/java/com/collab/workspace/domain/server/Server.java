package com.collab.workspace.domain.server;

import java.time.Instant;

public record Server(Long id, String name, Long ownerId, Instant createdAt) {
}
