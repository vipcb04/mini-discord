package com.collab.messaging.domain.decorator;

import com.collab.messaging.domain.MessageContentDecorator;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pattern: DECORATOR | Role: Concrete Decorator (Discord Markdown formatting)
 * Transforms `code`, **bold**, ~~strike~~, and *italic* into safe structured tokens for UI rendering.
 * Inline code spans are protected from bold/italic/strike transformations.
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

        // 1. Extract inline code spans first so *, **, ~~ inside code are NOT transformed
        List<String> codeSpans = new ArrayList<>();
        Matcher codeMatcher = CODE_PATTERN.matcher(text);
        StringBuilder protectedText = new StringBuilder();
        while (codeMatcher.find()) {
            String placeholder = "\u0000CODE_" + codeSpans.size() + "\u0000";
            codeSpans.add("[[CODE:" + codeMatcher.group(1) + "]]");
            codeMatcher.appendReplacement(protectedText, Matcher.quoteReplacement(placeholder));
        }
        codeMatcher.appendTail(protectedText);
        text = protectedText.toString();

        // 2. Apply bold, strikethrough, and italic on non-code text
        text = BOLD_PATTERN.matcher(text).replaceAll("[[BOLD:$1]]");
        text = STRIKE_PATTERN.matcher(text).replaceAll("[[STRIKE:$1]]");
        text = ITALIC_PATTERN.matcher(text).replaceAll("[[ITALIC:$1]]");

        // 3. Restore protected inline code spans
        for (int i = 0; i < codeSpans.size(); i++) {
            text = text.replace("\u0000CODE_" + i + "\u0000", codeSpans.get(i));
        }
        return text;
    }
}
