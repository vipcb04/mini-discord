package com.collab.workspace.domain;

/**
 * [GoF FACTORY METHOD PATTERN - Owned by Member 1]
 * Creates different channel types (TEXT, ANNOUNCEMENT, READ_ONLY) with type-specific default rules.
 */
public interface ChannelFactory {
    ChannelNode createChannel(String type, Long id, String name);
}
