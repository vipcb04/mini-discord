package com.collab.messaging.domain.decorator;

import com.collab.messaging.domain.MessageContentDecorator;

import java.util.regex.Pattern;

/**
 * Pattern: DECORATOR | Role: Concrete Decorator (Spoiler masking)
 * Converts ||secret text|| into [[SPOILER:secret text]] tokens so UI renders click-to-reveal spoilers safely.
 */
public final class SpoilerDecorator extends BaseMessageDecorator {

    private static final Pattern SPOILER_PATTERN = Pattern.compile("\\|\\|(.+?)\\|\\|");

    public SpoilerDecorator(MessageContentDecorator wrapped) {
        super(wrapped);
    }

    @Override
    public String render() {
        return SPOILER_PATTERN.matcher(wrapped.render()).replaceAll("[[SPOILER:$1]]");
    }
}
