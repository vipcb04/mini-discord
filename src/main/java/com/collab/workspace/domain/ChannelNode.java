package com.collab.workspace.domain;

import com.collab.shared.kernel.PermissionBit;

/**
 * [GoF COMPOSITE PATTERN - Owned by Member 1]
 * Common abstraction for both Category (Composite) and Channel (Leaf)
 * to support Discord-style hierarchical permission inheritance.
 */
public interface ChannelNode {
    Long getId();
    String getName();
    boolean allows(Long roleId, PermissionBit permission);
    void applyPermissionOverwrite(Long roleId, long allowMask, long denyMask);
}
