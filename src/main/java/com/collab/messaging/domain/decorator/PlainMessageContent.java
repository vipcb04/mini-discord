package com.collab.messaging.domain.decorator;

import com.collab.messaging.domain.MessageContentDecorator;

/**
 * Pattern: DECORATOR | Role: Concrete Component
 */
public final class PlainMessageContent implements MessageContentDecorator {

    private final String content;

    public PlainMessageContent(String content) {
        this.content = content == null ? "" : content;
    }

    @Override
    public String render() {
        return content;
    }
}
