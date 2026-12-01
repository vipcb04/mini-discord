package com.collab.workspace.domain.channel;

/**
 * Pattern: FACTORY METHOD | Role: Creator | Why: Centralizes channel validation, default synchronization and parent attachment.
 */
public abstract class ChannelFactory {

    public final ChannelLeaf createChannel(Long id, String name, CategoryNode parent) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Channel name must not be blank");
        }
        if (name.length() > 100) {
            throw new IllegalArgumentException("Channel name must not exceed 100 characters");
        }

        ChannelLeaf channel = newChannel(id, name);
        if (channel == null) {
            throw new IllegalStateException("Channel factory returned null");
        }
        channel.setSyncPermissions(true);
        if (parent != null) {
            parent.addChild(channel);
        }
        return channel;
    }

    protected abstract ChannelLeaf newChannel(Long id, String name);
}
