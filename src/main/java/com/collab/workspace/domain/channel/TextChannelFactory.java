package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionOverwrite;

/**
 * Pattern: FACTORY METHOD | Role: ConcreteCreator | Why: Creates text channel products with no additional overwrite.
 */
public final class TextChannelFactory extends ChannelFactory {
    @Override
    protected ChannelLeaf newChannel(Long id, String name) {
        return new TextChannel(id, name, PermissionOverwrite.EMPTY, true);
    }
}
