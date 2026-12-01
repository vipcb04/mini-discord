package com.collab.messaging.application;

import com.collab.messaging.application.port.DmRepositoryPort;
import com.collab.messaging.application.port.MessageRepositoryPort;
import com.collab.messaging.domain.Message;
import com.collab.messaging.domain.MessagingDomainException;
import com.collab.messaging.domain.decorator.MessageDecoratorPipeline;
import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.PermissionQueryPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Pattern: CQRS (Query Side) + Cursor-based Pagination (Snowflake ID, NO OFFSET).
 * Supports both Server Channels and 1-on-1 DM Channels + Pinned Messages lookup.
 */
@Service
@Transactional(readOnly = true)
public class MessageQueryService {

    private static final List<String> ALLOWED_EMOJIS = List.of("👍", "❤️", "😂", "😮", "🔥", "🎉");

    private final MessageRepositoryPort messageRepository;
    private final PermissionQueryPort permissionQuery;
    private final int defaultPageSize;
    private DmRepositoryPort dmRepository;

    public MessageQueryService(
            MessageRepositoryPort messageRepository,
            PermissionQueryPort permissionQuery,
            @Value("${messaging.cursor.default-page-size:50}") int defaultPageSize
    ) {
        this.messageRepository = messageRepository;
        this.permissionQuery = permissionQuery;
        this.defaultPageSize = defaultPageSize;
    }

    @Autowired(required = false)
    public void setDmRepository(DmRepositoryPort dmRepository) {
        this.dmRepository = dmRepository;
    }

    public CursorMessagePage getChannelHistory(Long channelId, Long userId, Long beforeId, Integer limit) {
        verifyCanView(channelId, userId);

        int pageSize = (limit == null || limit < 1 || limit > 100) ? defaultPageSize : limit;
        List<MessageRepositoryPort.StoredMessage> fetched =
                messageRepository.findChannelMessagesBefore(channelId, beforeId, pageSize + 1);

        boolean hasMore = fetched.size() > pageSize;
        List<MessageRepositoryPort.StoredMessage> slice = hasMore ? fetched.subList(0, pageSize) : fetched;

        List<Long> ids = slice.stream().map(MessageRepositoryPort.StoredMessage::id).toList();
        Map<Long, List<MessageRepositoryPort.StoredReaction>> reactionsByMsg =
                ids.isEmpty() ? Map.of() : messageRepository.findReactionsByMessageIds(ids);

        Long nextCursor = slice.isEmpty() ? null : slice.get(slice.size() - 1).id();
        List<Message> chronological = mapMessages(slice, reactionsByMsg, userId);
        Collections.reverse(chronological);

        return new CursorMessagePage(chronological, hasMore ? nextCursor : null, hasMore);
    }

    public List<Message> getPinnedMessages(Long channelId, Long userId) {
        verifyCanView(channelId, userId);
        List<MessageRepositoryPort.StoredMessage> pinned = messageRepository.findPinnedInChannel(channelId);
        if (pinned.isEmpty()) {
            return List.of();
        }
        List<Long> ids = pinned.stream().map(MessageRepositoryPort.StoredMessage::id).toList();
        Map<Long, List<MessageRepositoryPort.StoredReaction>> reactionsByMsg =
                messageRepository.findReactionsByMessageIds(ids);
        return mapMessages(pinned, reactionsByMsg, userId);
    }

    private void verifyCanView(Long channelId, Long userId) {
        if (dmRepository != null) {
            var dm = dmRepository.findById(channelId);
            if (dm.isPresent()) {
                if (!dm.get().hasParticipant(userId)) {
                    throw new MessagingDomainException("FORBIDDEN", "Bạn không thuộc cuộc trò chuyện riêng này.");
                }
                return;
            }
        }
        if (!permissionQuery.hasPermission(userId, channelId, PermissionBit.VIEW_CHANNEL)) {
            throw new MessagingDomainException("FORBIDDEN", "Bạn không có quyền xem tin nhắn trong kênh này.");
        }
    }

    private List<Message> mapMessages(
            List<MessageRepositoryPort.StoredMessage> slice,
            Map<Long, List<MessageRepositoryPort.StoredReaction>> reactionsByMsg,
            Long userId
    ) {
        List<Message> result = new ArrayList<>(slice.size());
        for (MessageRepositoryPort.StoredMessage stored : slice) {
            List<MessageRepositoryPort.StoredReaction> rawReactions =
                    reactionsByMsg.getOrDefault(stored.id(), List.of());
            List<Message.ReactionSummary> reactions = ALLOWED_EMOJIS.stream()
                    .map(emoji -> {
                        long count = rawReactions.stream().filter(r -> emoji.equals(r.emoji())).count();
                        boolean mine = rawReactions.stream()
                                .anyMatch(r -> emoji.equals(r.emoji()) && r.userId().equals(userId));
                        return new Message.ReactionSummary(emoji, count, mine);
                    })
                    .filter(r -> r.count() > 0)
                    .toList();

            result.add(new Message(
                    stored.id(),
                    stored.channelId(),
                    stored.senderId(),
                    stored.content(),
                    MessageDecoratorPipeline.render(stored.content(), stored.edited()),
                    stored.edited(),
                    stored.pinned(),
                    stored.createdAt(),
                    stored.updatedAt(),
                    reactions
            ));
        }
        return result;
    }

    public record CursorMessagePage(
            List<Message> messages,
            Long nextCursor,
            boolean hasMore
    ) {}
}
