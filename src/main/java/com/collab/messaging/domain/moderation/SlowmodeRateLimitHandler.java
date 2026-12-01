package com.collab.messaging.domain.moderation;

import com.collab.messaging.domain.ModerationHandler;

/**
 * Pattern: CHAIN OF RESPONSIBILITY | Role: Concrete Handler (2)
 * Enforces per-channel slowmode rate limit (backed by Redis TTL).
 */
public final class SlowmodeRateLimitHandler extends ModerationHandler {

    @FunctionalInterface
    public interface SlowmodeChecker {
        /**
         * @return remaining cooldown seconds (0 if allowed to send now)
         */
        long remainingCooldownSeconds(Long channelId, Long userId);
    }

    private final SlowmodeChecker slowmodeChecker;

    public SlowmodeRateLimitHandler(SlowmodeChecker slowmodeChecker) {
        this.slowmodeChecker = slowmodeChecker;
    }

    @Override
    protected ModerationResult check(MessageContext context) {
        long remaining = slowmodeChecker.remainingCooldownSeconds(context.channelId(), context.userId());
        if (remaining > 0) {
            return ModerationResult.reject(
                    "SLOWMODE_ACTIVE",
                    "Chế độ chậm (Slowmode) đang bật. Vui lòng đợi " + remaining + " giây trước khi gửi tiếp."
            );
        }
        return ModerationResult.ok();
    }
}
