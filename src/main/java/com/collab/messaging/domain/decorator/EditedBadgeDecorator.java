package com.collab.messaging.domain.decorator;

import com.collab.messaging.domain.MessageContentDecorator;

/**
 * Pattern: DECORATOR | Role: Concrete Decorator (Edited badge)
 * Appends " (đã chỉnh sửa)" when the message has been edited.
 */
public final class EditedBadgeDecorator extends BaseMessageDecorator {

    private final boolean edited;

    public EditedBadgeDecorator(MessageContentDecorator wrapped, boolean edited) {
        super(wrapped);
        this.edited = edited;
    }

    @Override
    public String render() {
        String rendered = wrapped.render();
        return edited ? rendered + " (đã chỉnh sửa)" : rendered;
    }
}
