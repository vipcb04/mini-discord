package com.collab.messaging.domain;

/**
 * [GoF COMMAND PATTERN - Owned by Member 2]
 * Implemented by /clear, /slowmode, /mute (with /unmute as undo()).
 */
public interface SlashCommand {
    String name();
    String execute(CommandContext context);
    default String undo(CommandContext context) {
        return "Undo is not supported for /" + name();
    }

    record CommandContext(Long executorId, Long channelId, String[] args) {}
}
