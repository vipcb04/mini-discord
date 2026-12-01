package com.collab.workspace.domain.channel;

/**
 * Pattern: FACTORY METHOD | Role: Domain Exception | Why: Reports requests for channel types without a registered creator.
 */
public final class UnsupportedChannelTypeException extends RuntimeException {
    public UnsupportedChannelTypeException(ChannelType type) {
        super("Unsupported channel type: " + type);
    }
}
