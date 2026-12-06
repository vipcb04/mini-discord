package com.collab.messaging.application;

import com.collab.messaging.application.port.DmRepositoryPort;
import com.collab.messaging.application.port.MessageRepositoryPort;
import com.collab.messaging.application.port.MessagingEventPublisherPort;
import com.collab.messaging.application.port.ModerationStatePort;
import com.collab.messaging.application.port.RealtimeBroadcastPort;
import org.springframework.beans.factory.annotation.Autowired;
import com.collab.messaging.domain.Message;
import com.collab.messaging.domain.MessagingDomainException;
import com.collab.messaging.domain.ModerationHandler;
import com.collab.messaging.domain.SlashCommand;
import com.collab.messaging.domain.command.CommandInvoker;
import com.collab.messaging.domain.command.SlashCommandGateway;
import com.collab.messaging.domain.decorator.MessageDecoratorPipeline;
import com.collab.messaging.domain.moderation.AutoModFilterHandler;
import com.collab.messaging.domain.moderation.MentionParserHandler;
import com.collab.messaging.domain.moderation.MuteCheckHandler;
import com.collab.messaging.domain.moderation.PermissionCheckHandler;
import com.collab.messaging.domain.moderation.SlowmodeRateLimitHandler;
import com.collab.shared.event.CollabEvents;
import com.collab.shared.kernel.PermissionBit;
import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.PermissionQueryPort;
import com.collab.workspace.application.WorkspaceQueryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pattern: CQRS (Command Side)
 * Handles all write operations: send message (with Moderation Chain + Decorator + Snowflake ID),
 * Slash Commands (Command Pattern), edit, delete, and reaction toggle.
 */
@Service
public class MessageCommandService {

    private static final List<String> ALLOWED_REACTIONS = List.of("👍", "❤️", "😂", "😮", "🔥", "🎉");

    private final MessageRepositoryPort messageRepository;
    private final ModerationStatePort moderationState;
    private final RealtimeBroadcastPort realtimeBroadcast;
    private final MessagingEventPublisherPort eventPublisher;
    private final PermissionQueryPort permissionQuery;
    private final WorkspaceQueryPort workspaceQuery;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final List<String> bannedWords;
    private final CommandInvoker commandInvoker;
    private DmRepositoryPort dmRepository;

    @Autowired(required = false)
    public void setDmRepository(DmRepositoryPort dmRepository) {
        this.dmRepository = dmRepository;
    }

    private boolean isDmChannel(Long channelId) {
        return dmRepository != null && dmRepository.findById(channelId).isPresent();
    }

    private boolean hasChannelOrDmPermission(Long userId, Long channelId, PermissionBit bit) {
        if (dmRepository != null) {
            var dm = dmRepository.findById(channelId);
            if (dm.isPresent()) {
                return dm.get().hasParticipant(userId);
            }
        }
        return permissionQuery.hasPermission(userId, channelId, bit);
    }

    public MessageCommandService(
            MessageRepositoryPort messageRepository,
            ModerationStatePort moderationState,
            RealtimeBroadcastPort realtimeBroadcast,
            MessagingEventPublisherPort eventPublisher,
            PermissionQueryPort permissionQuery,
            WorkspaceQueryPort workspaceQuery,
            SnowflakeIdGenerator snowflakeIdGenerator,
            @Value("${messaging.automod.banned-words:spam-link,badword1,badword2}") List<String> bannedWords
    ) {
        this.messageRepository = messageRepository;
        this.moderationState = moderationState;
        this.realtimeBroadcast = realtimeBroadcast;
        this.eventPublisher = eventPublisher;
        this.permissionQuery = permissionQuery;
        this.workspaceQuery = workspaceQuery;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.bannedWords = bannedWords;
        this.commandInvoker = CommandInvoker.defaults(createCommandGateway());
    }

    @Transactional
    public SendOutcome sendOrExecuteCommand(Long channelId, Long userId, String rawContent) {
        boolean dmMode = isDmChannel(channelId);
        WorkspaceQueryPort.ChannelMetadata channelInfo = dmMode ? null : workspaceQuery.getChannelInfo(channelId);
        Long serverId = channelInfo != null ? channelInfo.serverId() : 0L;
        int defaultSlowmode = channelInfo != null ? channelInfo.slowmodeSeconds() : 0;

        // 1. Slash Command path (GoF Command Pattern)
        if (commandInvoker.isSlashCommand(rawContent)) {
            SlashCommand.CommandResult cmdResult = commandInvoker.dispatch(serverId, userId, channelId, rawContent);
            if (!cmdResult.success()) {
                throw new MessagingDomainException("COMMAND_FAILED", cmdResult.message());
            }
            if (cmdResult.moderationAction() != null && cmdResult.targetUserId() != null) {
                eventPublisher.publishMemberModerated(new CollabEvents.MemberModeratedEvent(
                        serverId,
                        userId,
                        cmdResult.targetUserId(),
                        cmdResult.moderationAction(),
                        Instant.now()
                ));
            }
            realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                    "SYSTEM_COMMAND_EXECUTED",
                    channelId,
                    Map.of(
                            "executorId", userId.toString(),
                            "notice", cmdResult.message(),
                            "command", rawContent.trim()
                    )
            ));
            return SendOutcome.command(cmdResult.message());
        }

        // 2. Normal message path: GoF Chain of Responsibility (Moderation Pipeline)
        ModerationHandler chain = buildModerationChain(defaultSlowmode);
        ModerationHandler.MessageContext context = new ModerationHandler.MessageContext(serverId, userId, channelId, rawContent);
        ModerationHandler.ModerationResult moderation = chain.handle(context);
        if (!moderation.allowed()) {
            throw new MessagingDomainException(moderation.code(), moderation.reason());
        }

        // 3. Persist with 64-bit Snowflake ID
        long messageId = snowflakeIdGenerator.nextId();
        Instant now = Instant.now();
        MessageRepositoryPort.StoredMessage saved = messageRepository.save(
                new MessageRepositoryPort.StoredMessage(messageId, channelId, userId, rawContent.trim(), false, now, now)
        );

        // 4. Decorate content (GoF Decorator Pattern)
        String rendered = MessageDecoratorPipeline.render(saved.content(), saved.edited());
        Message message = new Message(
                saved.id(), saved.channelId(), saved.senderId(),
                saved.content(), rendered, saved.edited(),
                saved.createdAt(), saved.updatedAt(), List.of()
        );

        // 5. Broadcast across all nodes via Redis Pub/Sub Backplane
        Map<String, Object> broadcastPayload = new java.util.HashMap<>(toBroadcastMap(message));
        broadcastPayload.put("serverId", serverId != null ? serverId.toString() : "0");
        broadcastPayload.put("dm", dmMode);
        if (dmMode && dmRepository != null) {
            dmRepository.findById(channelId).ifPresent(dm ->
                    broadcastPayload.put("dmParticipants", List.of(dm.userAId().toString(), dm.userBId().toString()))
            );
        }
        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "MESSAGE_CREATED",
                channelId,
                broadcastPayload
        ));

        // 6. Publish Async Domain Events to RabbitMQ (AFTER_COMMIT)
        eventPublisher.publishMessageCreated(new CollabEvents.MessageCreatedEvent(
                saved.id(), saved.channelId(), saved.senderId(), saved.content(), now
        ));
        if (!context.mentionedUserIds().isEmpty()) {
            String snippet = saved.content().length() > 140
                    ? saved.content().substring(0, 140) + "..."
                    : saved.content();
            eventPublisher.publishMentionDetected(new CollabEvents.MentionDetectedEvent(
                    saved.id(), saved.channelId(), saved.senderId(), context.mentionedUserIds(), snippet, now
            ));
        }

        return SendOutcome.message(message);
    }

    @Transactional
    public Message editMessage(Long channelId, Long messageId, Long userId, String newContent) {
        if (newContent == null || newContent.isBlank()) {
            throw new MessagingDomainException("EMPTY_MESSAGE", "Nội dung tin nhắn không được để trống.");
        }
        MessageRepositoryPort.StoredMessage existing = messageRepository.findById(messageId)
                .filter(m -> m.channelId().equals(channelId))
                .orElseThrow(() -> new MessagingDomainException("MESSAGE_NOT_FOUND", "Không tìm thấy tin nhắn."));

        if (!existing.senderId().equals(userId)) {
            throw new MessagingDomainException("FORBIDDEN", "Bạn chỉ có thể chỉnh sửa tin nhắn của chính mình.");
        }

        // Re-run AutoMod filter on edited content
        ModerationHandler autoMod = new AutoModFilterHandler(bannedWords);
        ModerationHandler.ModerationResult mod = autoMod.handle(
                new ModerationHandler.MessageContext(null, userId, channelId, newContent)
        );
        if (!mod.allowed()) {
            throw new MessagingDomainException(mod.code(), mod.reason());
        }

        Instant now = Instant.now();
        MessageRepositoryPort.StoredMessage updated = messageRepository.save(
                new MessageRepositoryPort.StoredMessage(
                        existing.id(), existing.channelId(), existing.senderId(),
                        newContent.trim(), true, existing.pinned(), existing.createdAt(), now
                )
        );

        List<Message.ReactionSummary> reactions = summarizeReactions(
                messageRepository.findReactionsByMessageIds(List.of(messageId)).getOrDefault(messageId, List.of()),
                userId
        );
        Message message = new Message(
                updated.id(), updated.channelId(), updated.senderId(),
                updated.content(), MessageDecoratorPipeline.render(updated.content(), true),
                true, updated.pinned(), updated.createdAt(), updated.updatedAt(), reactions
        );

        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "MESSAGE_UPDATED",
                channelId,
                toBroadcastMap(message)
        ));
        return message;
    }

    @Transactional
    public void deleteMessage(Long channelId, Long messageId, Long userId) {
        MessageRepositoryPort.StoredMessage existing = messageRepository.findById(messageId)
                .filter(m -> m.channelId().equals(channelId))
                .orElseThrow(() -> new MessagingDomainException("MESSAGE_NOT_FOUND", "Không tìm thấy tin nhắn."));

        boolean isOwner = existing.senderId().equals(userId);
        boolean isModerator = permissionQuery.hasPermission(userId, channelId, PermissionBit.MANAGE_MESSAGES);
        if (!isOwner && !isModerator) {
            throw new MessagingDomainException("FORBIDDEN", "Bạn không có quyền xóa tin nhắn này.");
        }

        messageRepository.deleteById(messageId);
        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "MESSAGE_DELETED",
                channelId,
                Map.of("messageId", messageId.toString(), "channelId", channelId.toString())
        ));
    }

    @Transactional
    public List<Message.ReactionSummary> toggleReaction(Long channelId, Long messageId, Long userId, String emoji) {
        if (emoji == null || !ALLOWED_REACTIONS.contains(emoji)) {
            throw new MessagingDomainException("INVALID_REACTION", "Emoji chưa được hỗ trợ.");
        }
        messageRepository.findById(messageId)
                .filter(m -> m.channelId().equals(channelId))
                .orElseThrow(() -> new MessagingDomainException("MESSAGE_NOT_FOUND", "Không tìm thấy tin nhắn."));

        if (!hasChannelOrDmPermission(userId, channelId, PermissionBit.VIEW_CHANNEL)) {
            throw new MessagingDomainException("FORBIDDEN", "Bạn không có quyền truy cập kênh này.");
        }

        messageRepository.toggleReaction(messageId, userId, emoji);
        List<MessageRepositoryPort.StoredReaction> all =
                messageRepository.findReactionsByMessageIds(List.of(messageId)).getOrDefault(messageId, List.of());
        List<Message.ReactionSummary> summary = summarizeReactions(all, userId);

        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "REACTION_UPDATED",
                channelId,
                Map.of(
                        "messageId", messageId.toString(),
                        "channelId", channelId.toString(),
                        "reactions", summary.stream().map(r -> Map.of("emoji", r.emoji(), "count", r.count())).toList()
                )
        ));
        return summary;
    }

    public void broadcastTyping(Long channelId, Long userId, String displayName) {
        if (!hasChannelOrDmPermission(userId, channelId, PermissionBit.VIEW_CHANNEL)) {
            return;
        }
        String label = (displayName == null || displayName.isBlank()) ? ("User #" + userId) : displayName.trim();
        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "USER_TYPING",
                channelId,
                Map.of(
                        "userId", userId.toString(),
                        "displayName", label,
                        "channelId", channelId.toString()
                )
        ));
    }

    @Transactional
    public Message togglePin(Long channelId, Long messageId, Long userId) {
        MessageRepositoryPort.StoredMessage existing = messageRepository.findById(messageId)
                .filter(m -> m.channelId().equals(channelId))
                .orElseThrow(() -> new MessagingDomainException("MESSAGE_NOT_FOUND", "Không tìm thấy tin nhắn."));

        boolean allowed = existing.senderId().equals(userId)
                || hasChannelOrDmPermission(userId, channelId, PermissionBit.MANAGE_MESSAGES);
        if (!allowed) {
            throw new MessagingDomainException("FORBIDDEN", "Bạn không có quyền ghim tin nhắn này.");
        }

        MessageRepositoryPort.StoredMessage updated = messageRepository.togglePin(messageId)
                .orElseThrow(() -> new MessagingDomainException("MESSAGE_NOT_FOUND", "Không tìm thấy tin nhắn."));
        List<Message.ReactionSummary> reactions = summarizeReactions(
                messageRepository.findReactionsByMessageIds(List.of(messageId)).getOrDefault(messageId, List.of()),
                userId
        );
        Message msg = new Message(
                updated.id(), updated.channelId(), updated.senderId(),
                updated.content(), MessageDecoratorPipeline.render(updated.content(), updated.edited()),
                updated.edited(), updated.pinned(), updated.createdAt(), updated.updatedAt(), reactions
        );
        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "MESSAGE_UPDATED",
                channelId,
                toBroadcastMap(msg)
        ));
        return msg;
    }

    private ModerationHandler buildModerationChain(int defaultSlowmode) {
        ModerationHandler muteHandler = new MuteCheckHandler(moderationState::isUserMuted);
        ModerationHandler slowmodeHandler = new SlowmodeRateLimitHandler((chId, uId) -> {
            Integer override = moderationState.getChannelSlowmodeOverride(chId);
            int effective = override != null ? override : defaultSlowmode;
            return moderationState.checkAndRecordSlowmode(chId, uId, effective);
        });
        ModerationHandler permissionHandler = new PermissionCheckHandler(
                (uId, chId) -> hasChannelOrDmPermission(uId, chId, PermissionBit.SEND_MESSAGE)
        );
        ModerationHandler autoModHandler = new AutoModFilterHandler(bannedWords);
        ModerationHandler mentionHandler = new MentionParserHandler();

        muteHandler
                .linkWith(slowmodeHandler)
                .linkWith(permissionHandler)
                .linkWith(autoModHandler)
                .linkWith(mentionHandler);
        return muteHandler;
    }

    private SlashCommandGateway createCommandGateway() {
        return new SlashCommandGateway() {
            @Override
            public boolean canManageMessages(Long userId, Long channelId) {
                return permissionQuery.hasPermission(userId, channelId, PermissionBit.MANAGE_MESSAGES);
            }

            @Override
            public int deleteLatestMessages(Long channelId, int count) {
                int deleted = messageRepository.deleteLatestInChannel(channelId, count);
                if (deleted > 0) {
                    realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                            "CHANNEL_CLEARED",
                            channelId,
                            Map.of("channelId", channelId.toString(), "deletedCount", deleted)
                    ));
                }
                return deleted;
            }

            @Override
            public int getSlowmodeSeconds(Long channelId) {
                Integer override = moderationState.getChannelSlowmodeOverride(channelId);
                if (override != null) {
                    return override;
                }
                WorkspaceQueryPort.ChannelMetadata info = workspaceQuery.getChannelInfo(channelId);
                return info != null ? info.slowmodeSeconds() : 0;
            }

            @Override
            public void setSlowmodeSeconds(Long channelId, int seconds) {
                moderationState.setChannelSlowmodeOverride(channelId, seconds);
            }

            @Override
            public java.util.Optional<Integer> getPreviousSlowmodeSeconds(Long channelId) {
                return java.util.Optional.ofNullable(moderationState.getPreviousChannelSlowmode(channelId));
            }

            @Override
            public void savePreviousSlowmodeSeconds(Long channelId, int seconds) {
                moderationState.setPreviousChannelSlowmode(channelId, seconds);
            }

            @Override
            public void muteUser(Long channelId, Long targetUserId, long durationSeconds) {
                moderationState.muteUser(channelId, targetUserId, durationSeconds);
            }

            @Override
            public void unmuteUser(Long channelId, Long targetUserId) {
                moderationState.unmuteUser(channelId, targetUserId);
            }
        };
    }

    private List<Message.ReactionSummary> summarizeReactions(List<MessageRepositoryPort.StoredReaction> raw, Long currentUserId) {
        return ALLOWED_REACTIONS.stream()
                .map(emoji -> {
                    long count = raw.stream().filter(r -> emoji.equals(r.emoji())).count();
                    boolean mine = raw.stream().anyMatch(r -> emoji.equals(r.emoji()) && r.userId().equals(currentUserId));
                    return new Message.ReactionSummary(emoji, count, mine);
                })
                .filter(r -> r.count() > 0)
                .toList();
    }

    private Map<String, Object> toBroadcastMap(Message message) {
        return Map.of(
                "id", message.id().toString(),
                "channelId", message.channelId().toString(),
                "senderId", message.senderId().toString(),
                "rawContent", message.rawContent(),
                "renderedContent", message.renderedContent(),
                "edited", message.edited(),
                "pinned", message.pinned(),
                "createdAt", message.createdAt().toString(),
                "updatedAt", message.updatedAt().toString(),
                "reactions", message.reactions().stream()
                        .map(r -> Map.of("emoji", r.emoji(), "count", r.count()))
                        .toList()
        );
    }

    public record SendOutcome(boolean isCommand, Message message, String commandNotice) {
        public static SendOutcome message(Message msg) {
            return new SendOutcome(false, msg, null);
        }

        public static SendOutcome command(String notice) {
            return new SendOutcome(true, null, notice);
        }
    }
}
