package com.collab.messaging.domain.decorator;

import com.collab.messaging.domain.MessageContentDecorator;

/**
 * Composes all message content decorators in deterministic order:
 * Plain -> Spoiler -> Markdown -> MentionHighlight -> EditedBadge.
 */
public final class MessageDecoratorPipeline {

    private MessageDecoratorPipeline() {}

    public static String render(String rawContent, boolean edited) {
        MessageContentDecorator chain = new PlainMessageContent(rawContent);
        chain = new SpoilerDecorator(chain);
        chain = new MarkdownDecorator(chain);
        chain = new MentionHighlightDecorator(chain);
        chain = new EditedBadgeDecorator(chain, edited);
        return chain.render();
    }
}
