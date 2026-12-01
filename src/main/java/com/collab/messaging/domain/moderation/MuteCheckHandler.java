package com.collab.messaging.domain.moderation;

import com.collab.messaging.domain.ModerationHandler;

import java.util.function.BiPredicate;

/**
 * Pattern: CHAIN OF RESPONSIBILITY | Role: Concrete Handler (1)
 * Blocks users currently muted in the channel via /mute command.
 */
public final class MuteCheckHandler extends ModerationHandler {

    private final BiPredicate<Long, Long> isUserMuted;

    public MuteCheckHandler(BiPredicate<Long, Long> isUserMuted) {
        this.isUserMuted = isUserMuted;
    }

    @Override
    protected ModerationResult check(MessageContext context) {
        if (isUserMuted.test(context.channelId(), context.userId())) {
            return ModerationResult.reject("USER_MUTED", "Bạn đang bị tắt tiếng (/mute) trong kênh này.");
        }
        return ModerationResult.ok();
    }
}
