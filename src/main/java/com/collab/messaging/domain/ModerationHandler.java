package com.collab.messaging.domain;

/**
 * [GoF CHAIN OF RESPONSIBILITY PATTERN - Owned by Member 2]
 * Pipeline before persisting/broadcasting a message:
 * SlowmodeRateLimitHandler -> PermissionCheckHandler -> AutoModFilterHandler -> MentionParserHandler.
 */
public abstract class ModerationHandler {

    private ModerationHandler next;

    public ModerationHandler linkWith(ModerationHandler next) {
        this.next = next;
        return next;
    }

    public final ModerationResult handle(MessageContext context) {
        ModerationResult result = check(context);
        if (!result.allowed()) {
            return result;
        }
        if (next != null) {
            return next.handle(context);
        }
        return ModerationResult.ok();
    }

    protected abstract ModerationResult check(MessageContext context);

    public record MessageContext(Long userId, Long channelId, String rawContent) {}

    public record ModerationResult(boolean allowed, String reason) {
        public static ModerationResult ok() {
            return new ModerationResult(true, null);
        }

        public static ModerationResult reject(String reason) {
            return new ModerationResult(false, reason);
        }
    }
}
