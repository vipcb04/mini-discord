package com.collab.messaging.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pattern: CHAIN OF RESPONSIBILITY | Role: Base Handler
 * Pipeline before persisting/broadcasting a message:
 * MuteCheckHandler -> SlowmodeRateLimitHandler -> PermissionCheckHandler -> AutoModFilterHandler -> MentionParserHandler.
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

    public static final class MessageContext {
        private final Long serverId;
        private final Long userId;
        private final Long channelId;
        private final String rawContent;
        private final List<Long> mentionedUserIds = new ArrayList<>();

        public MessageContext(Long serverId, Long userId, Long channelId, String rawContent) {
            this.serverId = serverId;
            this.userId = userId;
            this.channelId = channelId;
            this.rawContent = rawContent;
        }

        public Long serverId() {
            return serverId;
        }

        public Long userId() {
            return userId;
        }

        public Long channelId() {
            return channelId;
        }

        public String rawContent() {
            return rawContent;
        }

        public void addMentionedUserId(Long targetUserId) {
            if (targetUserId != null && !mentionedUserIds.contains(targetUserId)) {
                mentionedUserIds.add(targetUserId);
            }
        }

        public List<Long> mentionedUserIds() {
            return Collections.unmodifiableList(mentionedUserIds);
        }
    }

    public record ModerationResult(boolean allowed, String code, String reason) {
        public static ModerationResult ok() {
            return new ModerationResult(true, null, null);
        }

        public static ModerationResult reject(String code, String reason) {
            return new ModerationResult(false, code, reason);
        }

        public static ModerationResult reject(String reason) {
            return new ModerationResult(false, "MODERATION_REJECTED", reason);
        }
    }
}
