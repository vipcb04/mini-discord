package com.collab.messaging.domain.moderation;

import com.collab.messaging.domain.ModerationHandler;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pattern: CHAIN OF RESPONSIBILITY | Role: Concrete Handler (5)
 * Parses @<userId> mentions from message content into MessageContext for async RabbitMQ notification.
 */
public final class MentionParserHandler extends ModerationHandler {

    private static final Pattern USER_MENTION_PATTERN = Pattern.compile("@(\\d{1,19})\\b");

    @Override
    protected ModerationResult check(MessageContext context) {
        if (context.rawContent() != null) {
            Matcher matcher = USER_MENTION_PATTERN.matcher(context.rawContent());
            while (matcher.find()) {
                try {
                    long targetUserId = Long.parseLong(matcher.group(1));
                    if (!Long.valueOf(targetUserId).equals(context.userId())) {
                        context.addMentionedUserId(targetUserId);
                    }
                } catch (NumberFormatException ignored) {
                    // Ignore out-of-range numeric tokens
                }
            }
        }
        return ModerationResult.ok();
    }
}
