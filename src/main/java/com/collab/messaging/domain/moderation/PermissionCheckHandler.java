package com.collab.messaging.domain.moderation;

import com.collab.messaging.domain.ModerationHandler;

import java.util.function.BiPredicate;

/**
 * Pattern: CHAIN OF RESPONSIBILITY | Role: Concrete Handler (3)
 * Verifies SEND_MESSAGE permission via Workspace PermissionQueryPort.
 */
public final class PermissionCheckHandler extends ModerationHandler {

    private final BiPredicate<Long, Long> canSendMessage;

    public PermissionCheckHandler(BiPredicate<Long, Long> canSendMessage) {
        this.canSendMessage = canSendMessage;
    }

    @Override
    protected ModerationResult check(MessageContext context) {
        if (!canSendMessage.test(context.userId(), context.channelId())) {
            return ModerationResult.reject("FORBIDDEN", "Bạn không có quyền gửi tin nhắn trong kênh này.");
        }
        return ModerationResult.ok();
    }
}
