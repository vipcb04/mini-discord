package com.collab.workspace.domain.channel;

/**
 * Pattern: FACTORY METHOD | Role: Product Type Key | Why: Provides stable keys for selecting registered channel creators.
 */
public enum ChannelType {
    TEXT,
    ANNOUNCEMENT,
    READ_ONLY,
    VOICE
}
