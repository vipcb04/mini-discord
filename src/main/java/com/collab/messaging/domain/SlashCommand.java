package com.collab.messaging.domain;

/**
 * Pattern: COMMAND | Role: Command Interface
 * Implemented by /clear, /slowmode, /mute (with /unmute calling undo()).
 */
public interface SlashCommand {
    String name();
    CommandResult execute(CommandContext context);
    default CommandResult undo(CommandContext context) {
        return CommandResult.fail("Lệnh /" + name() + " không hỗ trợ hoàn tác (undo).");
    }

    record CommandContext(Long serverId, Long executorId, Long channelId, String[] args) {}

    record CommandResult(boolean success, String message, Long targetUserId, String moderationAction) {
        public static CommandResult ok(String message) {
            return new CommandResult(true, message, null, null);
        }

        public static CommandResult okModerated(String message, Long targetUserId, String moderationAction) {
            return new CommandResult(true, message, targetUserId, moderationAction);
        }

        public static CommandResult fail(String message) {
            return new CommandResult(false, message, null, null);
        }
    }
}
