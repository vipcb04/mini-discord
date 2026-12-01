package com.collab.messaging.domain.command;

import com.collab.messaging.domain.SlashCommand;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;

/**
 * Pattern: COMMAND | Role: Invoker
 * Parses slash-command text (/clear, /slowmode, /mute, /unmute) and dispatches to the registered command.
 */
public final class CommandInvoker {

    private final Map<String, SlashCommand> commands;

    public CommandInvoker(Map<String, SlashCommand> commands) {
        this.commands = Map.copyOf(commands);
    }

    public static CommandInvoker defaults(SlashCommandGateway gateway) {
        ClearMessagesCommand clear = new ClearMessagesCommand(gateway);
        SlowmodeCommand slowmode = new SlowmodeCommand(gateway);
        MuteUserCommand mute = new MuteUserCommand(gateway);
        return new CommandInvoker(Map.of(
                clear.name(), clear,
                slowmode.name(), slowmode,
                mute.name(), mute
        ));
    }

    public boolean isSlashCommand(String rawContent) {
        return rawContent != null && rawContent.trim().startsWith("/");
    }

    public SlashCommand.CommandResult dispatch(Long serverId, Long executorId, Long channelId, String rawContent) {
        if (!isSlashCommand(rawContent)) {
            return SlashCommand.CommandResult.fail("Không phải lệnh Slash Command.");
        }
        String[] parts = rawContent.trim().split("\\s+");
        String commandName = parts[0].substring(1).toLowerCase(Locale.ROOT);
        String[] args = parts.length > 1 ? Arrays.copyOfRange(parts, 1, parts.length) : new String[0];
        SlashCommand.CommandContext ctx = new SlashCommand.CommandContext(serverId, executorId, channelId, args);

        if ("unmute".equals(commandName)) {
            SlashCommand muteCmd = commands.get("mute");
            return muteCmd != null ? muteCmd.undo(ctx) : SlashCommand.CommandResult.fail("Lệnh /unmute chưa được đăng ký.");
        }
        if ("undo-slowmode".equals(commandName)) {
            SlashCommand slowmodeCmd = commands.get("slowmode");
            return slowmodeCmd != null ? slowmodeCmd.undo(ctx) : SlashCommand.CommandResult.fail("Lệnh /slowmode chưa được đăng ký.");
        }

        SlashCommand command = commands.get(commandName);
        if (command == null) {
            return SlashCommand.CommandResult.fail(
                    "Lệnh /" + commandName + " không tồn tại. Các lệnh hỗ trợ: /clear, /slowmode, /mute, /unmute."
            );
        }
        return command.execute(ctx);
    }
}
