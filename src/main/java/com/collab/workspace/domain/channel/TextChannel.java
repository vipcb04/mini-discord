package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionOverwrite;

/**
 * Pattern: FACTORY METHOD | Role: ConcreteProduct | Why: Represents a normal text channel created by TextChannelFactory.
 */
public final class TextChannel extends ChannelLeaf {
    public TextChannel(Long id, String name, PermissionOverwrite overwrite, boolean syncPermissions) {
        super(id, name, overwrite, syncPermissions);
    }

    public TextChannel(Long id, String name) {
        this(id, name, PermissionOverwrite.EMPTY, false);
    }

    @Override
    public NodeType type() {
        return NodeType.TEXT;
    }
}
