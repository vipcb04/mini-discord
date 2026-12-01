package com.collab.workspace.domain.permission;

/**
 * Pattern: Enum | Role: Value Object | Why: Represents Discord-style permission flags as typed bit masks.
 */
public enum PermissionBit {
    VIEW_CHANNEL(1L << 0),
    SEND_MESSAGE(1L << 1),
    MANAGE_MESSAGES(1L << 2),
    ADMIN(1L << 3);

    private final long mask;

    PermissionBit(long mask) {
        this.mask = mask;
    }

    public long mask() {
        return mask;
    }
}
