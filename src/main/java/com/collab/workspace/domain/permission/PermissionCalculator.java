package com.collab.workspace.domain.permission;

/**
 * Pattern: Strategy | Role: Policy | Why: Centralizes Discord-style permission precedence for roles, categories and channels.
 */
public final class PermissionCalculator {

    public PermissionCalculator() {
    }

    public static long compute(
            long baseRoleMask,
            PermissionOverwrite category,
            PermissionOverwrite channel
    ) {
        PermissionOverwrite selectedCategory = category == null ? PermissionOverwrite.EMPTY : category;
        PermissionOverwrite selectedChannel = channel == null ? PermissionOverwrite.EMPTY : channel;

        if ((baseRoleMask & PermissionBit.ADMIN.mask()) != 0L
                || (selectedCategory.allow() & PermissionBit.ADMIN.mask()) != 0L
                || (selectedChannel.allow() & PermissionBit.ADMIN.mask()) != 0L) {
            return combine(PermissionBit.values());
        }

        long effectiveMask = apply(baseRoleMask, category);
        effectiveMask = apply(effectiveMask, channel);
        return effectiveMask;
    }

    public static boolean has(long mask, PermissionBit bit) {
        if ((mask & PermissionBit.ADMIN.mask()) != 0L) {
            return true;
        }
        return (mask & bit.mask()) != 0L;
    }

    public static long combine(PermissionBit... permissions) {
        long mask = 0L;
        for (PermissionBit permission : permissions) {
            if (permission != null) {
                mask |= permission.mask();
            }
        }
        return mask;
    }

    public static long mask(PermissionBit... permissions) {
        return combine(permissions);
    }

    private static long apply(long baseMask, PermissionOverwrite overwrite) {
        PermissionOverwrite selected = overwrite == null ? PermissionOverwrite.EMPTY : overwrite;
        long effectiveMask = baseMask & ~selected.deny();
        return effectiveMask | selected.allow();
    }
}
