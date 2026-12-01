package com.collab.workspace.domain.server;

public record ServerRole(
        Long id,
        Long serverId,
        String name,
        long permissions,
        boolean isDefault
) {
}
