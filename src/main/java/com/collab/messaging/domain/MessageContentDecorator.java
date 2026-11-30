package com.collab.messaging.domain;

/**
 * [GoF DECORATOR PATTERN - Owned by Member 2]
 * Wraps plain message content with layers: SpoilerDecorator, MentionHighlightDecorator, EditedBadgeDecorator.
 */
public interface MessageContentDecorator {
    String render();
}
