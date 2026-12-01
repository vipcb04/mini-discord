package com.collab.workspace.domain.invite;

import java.time.Instant;
import java.util.Objects;

/**
 * Pattern: BUILDER | Role: Product | Why: Holds an invite's immutable configuration and controlled usage state.
 */
public final class InviteCode {
    private final String code;
    private final Long serverId;
    private final Long createdBy;
    private final Instant expiresAt;
    private final Integer maxUses;
    private int usedCount;
    private final long version;

    public InviteCode(
            String code,
            Long serverId,
            Long createdBy,
            Instant expiresAt,
            Integer maxUses,
            int usedCount,
            long version
    ) {
        this.code = code;
        this.serverId = serverId;
        this.createdBy = createdBy;
        this.expiresAt = expiresAt;
        this.maxUses = maxUses;
        this.usedCount = usedCount;
        this.version = version;
    }

    public String code() {
        return code;
    }

    public Long serverId() {
        return serverId;
    }

    public Long createdBy() {
        return createdBy;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public Integer maxUses() {
        return maxUses;
    }

    public int usedCount() {
        return usedCount;
    }

    public long version() {
        return version;
    }

    public boolean isUsable(Instant now) {
        Instant currentTime = Objects.requireNonNull(now, "now must not be null");
        boolean isExpired = expiresAt != null && !currentTime.isBefore(expiresAt);
        boolean isExhausted = maxUses != null && usedCount >= maxUses;
        return !isExpired && !isExhausted;
    }

    public void consume(Instant now) {
        Instant currentTime = Objects.requireNonNull(now, "now must not be null");
        if (expiresAt != null && !currentTime.isBefore(expiresAt)) {
            throw new InviteExpiredException(code);
        }
        if (maxUses != null && usedCount >= maxUses) {
            throw new InviteExhaustedException(code);
        }
        usedCount++;
    }
}
