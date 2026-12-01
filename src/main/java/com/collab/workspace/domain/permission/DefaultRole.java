package com.collab.workspace.domain.permission;

/**
 * Pattern: Enum | Role: Role Configuration | Why: Defines repeatable base permission masks for default workspace roles.
 */
public enum DefaultRole {
    ADMIN(PermissionBit.values()),
    MOD(PermissionBit.VIEW_CHANNEL, PermissionBit.SEND_MESSAGE, PermissionBit.MANAGE_MESSAGES),
    MEMBER(PermissionBit.VIEW_CHANNEL, PermissionBit.SEND_MESSAGE);

    private final long baseMask;

    DefaultRole(PermissionBit... permissions) {
        this.baseMask = PermissionCalculator.combine(permissions);
    }

    public long baseMask() {
        return baseMask;
    }
}
