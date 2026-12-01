package com.collab.messaging.domain.decorator;

import com.collab.messaging.domain.MessageContentDecorator;

import java.util.regex.Pattern;

/**
 * Pattern: DECORATOR | Role: Concrete Decorator (Discord Markdown formatting)
 * Transforms `code`, **bold**, ~~strike~~, and *italic* into safe structured tokens for UI rendering.
 */
public final class MarkdownDecorator extends BaseMessageDecorator {

    private static final Pattern CODE_PATTERN = Pattern.compile("`([^`\\n]+)`");
    private static final Pattern BOLD_PATTERN = Pattern.compile("\\*\\*(.+?)\\*\\*");
    private static final Pattern STRIKE_PATTERN = Pattern.compile("~~(.+?)~~");
    private static final Pattern ITALIC_PATTERN = Pattern.compile("(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)");

    public MarkdownDecorator(MessageContentDecorator wrapped) {
        super(wrapped);
    }

    @Override
    public String render() {
        String text = wrapped.render();
        text = CODE_PATTERN.matcher(text).replaceAll("[[CODE:$1]]");
        text = BOLD_PATTERN.matcher(text).replaceAll("[[BOLD:$1]]");
        text = STRIKE_PATTERN.matcher(text).replaceAll("[[STRIKE:$1]]");
        text = ITALIC_PATTERN.matcher(text).replaceAll("[[ITALIC:$1]]");
        return text;
    }
}
