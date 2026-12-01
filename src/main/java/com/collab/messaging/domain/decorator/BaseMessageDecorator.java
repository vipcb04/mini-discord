package com.collab.messaging.domain.decorator;

import com.collab.messaging.domain.MessageContentDecorator;

/**
 * Pattern: DECORATOR | Role: Abstract Decorator
 */
public abstract class BaseMessageDecorator implements MessageContentDecorator {

    protected final MessageContentDecorator wrapped;

    protected BaseMessageDecorator(MessageContentDecorator wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public String render() {
        return wrapped.render();
    }
}
