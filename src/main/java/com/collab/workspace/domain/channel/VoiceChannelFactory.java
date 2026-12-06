package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionOverwrite;

/**
 * Pattern: FACTORY METHOD | Role: ConcreteCreator | Why: Creates voice channel products with default category permission sync.
 */
public final class VoiceChannelFactory extends ChannelFactory {
    @Override
    protected ChannelLeaf newChannel(Long id, String name) {
        return new VoiceChannel(id, name, PermissionOverwrite.EMPTY, true);
    }
}
