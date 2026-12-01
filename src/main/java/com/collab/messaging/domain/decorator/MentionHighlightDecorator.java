package com.collab.messaging.domain.decorator;

import com.collab.messaging.domain.MessageContentDecorator;

import java.util.regex.Pattern;

/**
 * Pattern: DECORATOR | Role: Concrete Decorator (Mention highlighting)
 * Converts @12345 into [[MENTION:12345]] tokens for UI highlight badges.
 */
public final class MentionHighlightDecorator extends BaseMessageDecorator {

    private static final Pattern MENTION_PATTERN = Pattern.compile("(?<!\\w)@(\\d{1,19})\\b");

    public MentionHighlightDecorator(MessageContentDecorator wrapped) {
        super(wrapped);
    }

    @Override
    public String render() {
        return MENTION_PATTERN.matcher(wrapped.render()).replaceAll("[[MENTION:$1]]");
    }
}
