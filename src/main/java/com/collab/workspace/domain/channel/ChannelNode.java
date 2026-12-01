package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.permission.PermissionOverwrite;

import java.util.List;
import java.util.Optional;

/**
 * Pattern: COMPOSITE | Role: Component | Why: Unifies category composites and channel leaves for uniform permission traversal.
 */
public interface ChannelNode {
    Long id();

    String name();

    NodeType type();

    Optional<ChannelNode> parent();

    PermissionOverwrite overwrite();

    boolean syncPermissions();

    List<ChannelNode> children();

    long effectiveMask(long baseRoleMask, PermissionCalculator calc);

    boolean isVisibleTo(long baseRoleMask, PermissionCalculator calc);
}
