package com.collab.workspace.domain.permission;

/**
 * Pattern: Value Object | Role: Immutable Permission Delta | Why: Carries allow and deny bit masks for a category or channel.
 */
public record PermissionOverwrite(long allow, long deny) {
    public static final PermissionOverwrite EMPTY = new PermissionOverwrite(0L, 0L);

    public PermissionOverwrite then(PermissionOverwrite later) {
        PermissionOverwrite next = later == null ? EMPTY : later;
        return new PermissionOverwrite(
                (allow & ~next.deny) | next.allow,
                (deny & ~next.allow) | next.deny
        );
    }
}
