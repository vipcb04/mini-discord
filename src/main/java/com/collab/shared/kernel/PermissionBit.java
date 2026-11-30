package com.collab.shared.kernel;

/**
 * 4 core Discord-style permission bits shared across Bounded Contexts.
 */
public enum PermissionBit {
    VIEW_CHANNEL(1L),
    SEND_MESSAGE(1L << 1),
    MANAGE_MESSAGES(1L << 2),
    ADMIN(1L << 3);

    private final long mask;

    PermissionBit(long mask) {
        this.mask = mask;
    }

    public long getMask() {
        return mask;
    }

    public static boolean hasPermission(long effectiveBitmask, PermissionBit bit) {
        if ((effectiveBitmask & ADMIN.mask) != 0) {
            return true;
        }
        return (effectiveBitmask & bit.mask) != 0;
    }
}
