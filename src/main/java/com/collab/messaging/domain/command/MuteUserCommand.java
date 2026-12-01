package com.collab.messaging.domain.command;

import com.collab.messaging.domain.SlashCommand;

/**
 * Pattern: COMMAND | Role: Concrete Command (/mute @<userId> [seconds], undo via /unmute @<userId>)
 * Mutes/unmutes a member in the channel and reports moderation metadata for RabbitMQ MemberModeratedEvent.
 */
public final class MuteUserCommand implements SlashCommand {

    private static final long DEFAULT_MUTE_SECONDS = 900L; // 15 minutes
    private final SlashCommandGateway gateway;

    public MuteUserCommand(SlashCommandGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public String name() {
        return "mute";
    }

    @Override
    public CommandResult execute(CommandContext context) {
        if (!gateway.canManageMessages(context.executorId(), context.channelId())) {
            return CommandResult.fail("Bạn cần quyền MANAGE_MESSAGES để dùng lệnh /mute.");
        }
        Long targetUserId = parseUserIdArg(context.args());
        if (targetUserId == null) {
            return CommandResult.fail("Cú pháp đúng: /mute @<userId> [số_giây]");
        }
        long duration = DEFAULT_MUTE_SECONDS;
        if (context.args().length >= 2) {
            try {
                duration = Long.parseLong(context.args()[1]);
                if (duration < 5 || duration > 86400) {
                    return CommandResult.fail("Thời gian mute phải từ 5 đến 86400 giây.");
                }
            } catch (NumberFormatException e) {
                return CommandResult.fail("Thời gian mute không hợp lệ.");
            }
        }
        gateway.muteUser(context.channelId(), targetUserId, duration);
        return CommandResult.okModerated(
                "Đã tắt tiếng người dùng @" + targetUserId + " trong " + duration + " giây.",
                targetUserId,
                "MUTE"
        );
    }

    @Override
    public CommandResult undo(CommandContext context) {
        if (!gateway.canManageMessages(context.executorId(), context.channelId())) {
            return CommandResult.fail("Bạn cần quyền MANAGE_MESSAGES để dùng lệnh /unmute.");
        }
        Long targetUserId = parseUserIdArg(context.args());
        if (targetUserId == null) {
            return CommandResult.fail("Cú pháp đúng: /unmute @<userId>");
        }
        gateway.unmuteUser(context.channelId(), targetUserId);
        return CommandResult.okModerated(
                "Đã gỡ tắt tiếng (undo /mute) cho người dùng @" + targetUserId + ".",
                targetUserId,
                "UNMUTE"
        );
    }

    private Long parseUserIdArg(String[] args) {
        if (args == null || args.length < 1 || args[0] == null) {
            return null;
        }
        String token = args[0].trim();
        if (token.startsWith("@")) {
            token = token.substring(1);
        }
        try {
            return Long.parseLong(token);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
