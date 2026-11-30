package com.collab.workspace.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * [GoF BUILDER PATTERN - Owned by Member 1]
 * Fluent builder with invariant validation for 6-char server Invite Codes.
 */
public class InviteCodeBuilder {

    private Long serverId;
    private Long createdByUserId;
    private int maxUses = 10;
    private Instant expiresAt = Instant.now().plusSeconds(86400);

    public InviteCodeBuilder forServer(Long serverId) {
        this.serverId = serverId;
        return this;
    }

    public InviteCodeBuilder createdBy(Long userId) {
        this.createdByUserId = userId;
        return this;
    }

    public InviteCodeBuilder maxUses(int maxUses) {
        if (maxUses < 1 || maxUses > 1000) {
            throw new IllegalArgumentException("maxUses must be between 1 and 1000");
        }
        this.maxUses = maxUses;
        return this;
    }

    public InviteCodeBuilder expiresAt(Instant expiresAt) {
        if (expiresAt.isBefore(Instant.now())) {
            throw new IllegalArgumentException("expiresAt must be in the future");
        }
        this.expiresAt = expiresAt;
        return this;
    }

    public InviteCodeSpec build() {
        if (serverId == null || createdByUserId == null) {
            throw new IllegalStateException("serverId and createdByUserId are required");
        }
        String code = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return new InviteCodeSpec(code, serverId, createdByUserId, maxUses, expiresAt);
    }

    public record InviteCodeSpec(
            String code,
            Long serverId,
            Long createdByUserId,
            int maxUses,
            Instant expiresAt
    ) {}
}
