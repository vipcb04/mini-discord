package com.collab.messaging.domain.command;

import com.collab.messaging.domain.SlashCommand;

/**
 * Pattern: COMMAND | Role: Concrete Command (/clear <count>)
 * Deletes the N most recent messages in the channel (1..100).
 */
public final class ClearMessagesCommand implements SlashCommand {

    private final SlashCommandGateway gateway;

    public ClearMessagesCommand(SlashCommandGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public String name() {
        return "clear";
    }

    @Override
    public CommandResult execute(CommandContext context) {
        if (!gateway.canManageMessages(context.executorId(), context.channelId())) {
            return CommandResult.fail("Bạn cần quyền MANAGE_MESSAGES để dùng lệnh /clear.");
        }
        int count = 10;
        if (context.args().length >= 1) {
            try {
                count = Integer.parseInt(context.args()[0]);
            } catch (NumberFormatException e) {
                return CommandResult.fail("Cú pháp đúng: /clear <số_lượng_1_đến_100>");
            }
        }
        if (count < 1 || count > 100) {
            return CommandResult.fail("Số lượng tin cần xóa phải nằm trong khoảng 1 đến 100.");
        }
        int deleted = gateway.deleteLatestMessages(context.channelId(), count);
        return CommandResult.ok("Đã xóa " + deleted + " tin nhắn gần nhất trong kênh.");
    }
}
