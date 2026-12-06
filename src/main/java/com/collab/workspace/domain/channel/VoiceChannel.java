package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionOverwrite;

/**
 * Pattern: FACTORY METHOD | Role: ConcreteProduct | Why: Represents a WebRTC voice channel created by VoiceChannelFactory.
 */
public final class VoiceChannel extends ChannelLeaf {
    public VoiceChannel(Long id, String name, PermissionOverwrite overwrite, boolean syncPermissions) {
        super(id, name, overwrite, syncPermissions);
    }

    public VoiceChannel(Long id, String name) {
        this(id, name, PermissionOverwrite.EMPTY, false);
    }

    @Override
    public NodeType type() {
        return NodeType.VOICE;
    }
}
