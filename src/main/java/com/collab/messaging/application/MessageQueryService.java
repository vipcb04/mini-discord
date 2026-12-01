package com.collab.messaging.application;

import com.collab.messaging.application.port.MessageRepositoryPort;
import com.collab.messaging.domain.Message;
import com.collab.messaging.domain.MessagingDomainException;
import com.collab.messaging.domain.decorator.MessageDecoratorPipeline;
import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.PermissionQueryPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Pattern: CQRS (Query Side) + Cursor-based Pagination (Snowflake ID, NO OFFSET).
 * Dedicated read-only service for loading message history and decorating content.
 */
@Service
@Transactional(readOnly = true)
public class MessageQueryService {

    private final MessageRepositoryPort messageRepository;
    private final PermissionQueryPort permissionQuery;
    private final int defaultPageSize;

    public MessageQueryService(
            MessageRepositoryPort messageRepository,
            PermissionQueryPort permissionQuery,
            @Value("${messaging.cursor.default-page-size:50}") int defaultPageSize
    ) {
        this.messageRepository = messageRepository;
        this.permissionQuery = permissionQuery;
        this.defaultPageSize = defaultPageSize;
    }

    public CursorMessagePage getChannelHistory(Long channelId, Long userId, Long beforeId, Integer limit) {
        if (!permissionQuery.hasPermission(userId, channelId, PermissionBit.VIEW_CHANNEL)) {
            throw new MessagingDomainException("FORBIDDEN", "Bạn không có quyền xem tin nhắn trong kênh này.");
        }

        int pageSize = (limit == null || limit < 1 || limit > 100) ? defaultPageSize : limit;
        // Fetch pageSize + 1 to accurately compute hasMore without running a slow COUNT(*)
        List<MessageRepositoryPort.StoredMessage> fetched =
                messageRepository.findChannelMessagesBefore(channelId, beforeId, pageSize + 1);

        boolean hasMore = fetched.size() > pageSize;
        List<MessageRepositoryPort.StoredMessage> slice = hasMore ? fetched.subList(0, pageSize) : fetched;

        List<Long> ids = slice.stream().map(MessageRepositoryPort.StoredMessage::id).toList();
        Map<Long, List<MessageRepositoryPort.StoredReaction>> reactionsByMsg =
                ids.isEmpty() ? Map.of() : messageRepository.findReactionsByMessageIds(ids);
        Map<Long, List<Long>> attachmentsByMessage =
                ids.isEmpty() ? Map.of() : messageRepository.findFileIdsByMessageIds(ids);

        // Next cursor is the oldest (smallest Snowflake ID) in this descending slice
        Long nextCursor = slice.isEmpty() ? null : slice.get(slice.size() - 1).id();

        // Reverse to chronological order (oldest -> newest) for chat rendering
        List<Message> chronological = new ArrayList<>(slice.size());
        for (MessageRepositoryPort.StoredMessage stored : slice) {
            List<MessageRepositoryPort.StoredReaction> rawReactions =
                    reactionsByMsg.getOrDefault(stored.id(), List.of());
            List<Message.ReactionSummary> reactions = List.of("👍", "❤️").stream()
                    .map(emoji -> {
                        long count = rawReactions.stream().filter(r -> emoji.equals(r.emoji())).count();
                        boolean mine = rawReactions.stream()
                                .anyMatch(r -> emoji.equals(r.emoji()) && r.userId().equals(userId));
                        return new Message.ReactionSummary(emoji, count, mine);
                    })
                    .filter(r -> r.count() > 0)
                    .toList();

            chronological.add(new Message(
                    stored.id(),
                    stored.channelId(),
                    stored.senderId(),
                    stored.content(),
                    MessageDecoratorPipeline.render(stored.content(), stored.edited()),
                    stored.edited(),
                    stored.createdAt(),
                    stored.updatedAt(),
                    reactions,
                    attachmentsByMessage.getOrDefault(stored.id(), List.of())
            ));
        }
        Collections.reverse(chronological);

        return new CursorMessagePage(chronological, hasMore ? nextCursor : null, hasMore);
    }

    public record CursorMessagePage(
            List<Message> messages,
            Long nextCursor,
            boolean hasMore
    ) {}
}
