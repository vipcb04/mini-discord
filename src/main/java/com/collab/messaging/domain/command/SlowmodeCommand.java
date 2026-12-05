package com.collab.messaging.domain.command;

import com.collab.messaging.domain.SlashCommand;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pattern: COMMAND | Role: Concrete Command (/slowmode <seconds>)
 * Sets per-channel slowmode cooldown and supports undo() restoring the previous interval.
 */
public final class SlowmodeCommand implements SlashCommand {

    private final SlashCommandGateway gateway;
    private final Map<Long, Integer> previousSlowmodeByChannel = new ConcurrentHashMap<>();

    public SlowmodeCommand(SlashCommandGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public String name() {
        return "slowmode";
    }

    @Override
    public CommandResult execute(CommandContext context) {
        if (!gateway.canManageMessages(context.executorId(), context.channelId())) {
            return CommandResult.fail("Bạn cần quyền MANAGE_MESSAGES để dùng lệnh /slowmode.");
        }
        if (context.args().length < 1) {
            return CommandResult.fail("Cú pháp đúng: /slowmode <số_giây_0_đến_300>");
        }
        int seconds;
        try {
            seconds = Integer.parseInt(context.args()[0]);
        } catch (NumberFormatException e) {
            return CommandResult.fail("Số giây slowmode không hợp lệ.");
        }
        if (seconds < 0 || seconds > 300) {
            return CommandResult.fail("Slowmode phải nằm trong khoảng 0 đến 300 giây.");
        }
        int previous = gateway.getSlowmodeSeconds(context.channelId());
        previousSlowmodeByChannel.put(context.channelId(), previous);
        gateway.savePreviousSlowmodeSeconds(context.channelId(), previous);
        gateway.setSlowmodeSeconds(context.channelId(), seconds);
        if (seconds == 0) {
            return CommandResult.ok("Đã tắt chế độ chậm (Slowmode = 0s) cho kênh này.");
        }
        return CommandResult.ok("Đã bật chế độ chậm (Slowmode = " + seconds + " giây) cho kênh này.");
    }

    @Override
    public CommandResult undo(CommandContext context) {
        if (!gateway.canManageMessages(context.executorId(), context.channelId())) {
            return CommandResult.fail("Bạn cần quyền MANAGE_MESSAGES để hoàn tác /slowmode.");
        }
        int previous = gateway.getPreviousSlowmodeSeconds(context.channelId())
                .orElseGet(() -> previousSlowmodeByChannel.getOrDefault(context.channelId(), 0));
        gateway.setSlowmodeSeconds(context.channelId(), previous);
        return CommandResult.ok("Đã hoàn tác Slowmode về " + previous + " giây.");
    }
}
