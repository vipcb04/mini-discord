package com.collab.messaging.infrastructure.persistence;

import com.collab.messaging.application.port.MessageRepositoryPort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Hexagonal Persistence Adapter for Messaging module (`messaging_core` database).
 * Strictly uses Snowflake ID Cursor Pagination via EntityManager.setMaxResults (ZERO OFFSET, ZERO Spring Pageable).
 */
@Repository
public class MessageRepositoryAdapter implements MessageRepositoryPort {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public StoredMessage save(StoredMessage message) {
        MessageEntity existing = entityManager.find(MessageEntity.class, message.id());
        if (existing == null) {
            MessageEntity entity = MessageEntity.builder()
                    .id(message.id())
                    .channelId(message.channelId())
                    .senderId(message.senderId())
                    .content(message.content())
                    .edited(message.edited())
                    .pinned(message.pinned())
                    .createdAt(message.createdAt())
                    .updatedAt(message.updatedAt())
                    .build();
            entityManager.persist(entity);
            return toStored(entity);
        }
        existing.setContent(message.content());
        existing.setEdited(message.edited());
        existing.setPinned(message.pinned());
        existing.setUpdatedAt(message.updatedAt());
        MessageEntity merged = entityManager.merge(existing);
        return toStored(merged);
    }

    @Override
    public Optional<StoredMessage> findById(Long messageId) {
        return Optional.ofNullable(entityManager.find(MessageEntity.class, messageId))
                .map(this::toStored);
    }

    @Override
    public List<StoredMessage> findChannelMessagesBefore(Long channelId, Long beforeId, int limit) {
        String jpql = beforeId == null
                ? "SELECT m FROM MessageEntity m WHERE m.channelId = :channelId ORDER BY m.id DESC"
                : "SELECT m FROM MessageEntity m WHERE m.channelId = :channelId AND m.id < :beforeId ORDER BY m.id DESC";

        TypedQuery<MessageEntity> query = entityManager.createQuery(jpql, MessageEntity.class)
                .setParameter("channelId", channelId)
                .setMaxResults(limit);
        if (beforeId != null) {
            query.setParameter("beforeId", beforeId);
        }
        return query.getResultList().stream().map(this::toStored).toList();
    }

    @Override
    public List<StoredMessage> findPinnedInChannel(Long channelId) {
        return entityManager.createQuery(
                        "SELECT m FROM MessageEntity m WHERE m.channelId = :channelId AND m.pinned = true ORDER BY m.id DESC",
                        MessageEntity.class
                )
                .setParameter("channelId", channelId)
                .setMaxResults(50)
                .getResultList()
                .stream()
                .map(this::toStored)
                .toList();
    }

    @Override
    public Optional<StoredMessage> togglePin(Long messageId) {
        MessageEntity entity = entityManager.find(MessageEntity.class, messageId);
        if (entity == null) {
            return Optional.empty();
        }
        entity.setPinned(!entity.isPinned());
        MessageEntity merged = entityManager.merge(entity);
        return Optional.of(toStored(merged));
    }

    @Override
    public void deleteById(Long messageId) {
        entityManager.createQuery("DELETE FROM MessageReactionEntity r WHERE r.messageId = :messageId")
                .setParameter("messageId", messageId)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM MessageEntity m WHERE m.id = :messageId")
                .setParameter("messageId", messageId)
                .executeUpdate();
    }

    @Override
    public int deleteLatestInChannel(Long channelId, int count) {
        List<Long> idsToDelete = entityManager.createQuery(
                        "SELECT m.id FROM MessageEntity m WHERE m.channelId = :channelId ORDER BY m.id DESC",
                        Long.class
                )
                .setParameter("channelId", channelId)
                .setMaxResults(count)
                .getResultList();

        if (idsToDelete.isEmpty()) {
            return 0;
        }
        entityManager.createQuery("DELETE FROM MessageReactionEntity r WHERE r.messageId IN :ids")
                .setParameter("ids", idsToDelete)
                .executeUpdate();
        return entityManager.createQuery("DELETE FROM MessageEntity m WHERE m.id IN :ids")
                .setParameter("ids", idsToDelete)
                .executeUpdate();
    }

    @Override
    public boolean toggleReaction(Long messageId, Long userId, String emoji) {
        List<MessageReactionEntity> existing = entityManager.createQuery(
                        "SELECT r FROM MessageReactionEntity r WHERE r.messageId = :messageId AND r.userId = :userId AND r.emoji = :emoji",
                        MessageReactionEntity.class
                )
                .setParameter("messageId", messageId)
                .setParameter("userId", userId)
                .setParameter("emoji", emoji)
                .setMaxResults(1)
                .getResultList();

        if (!existing.isEmpty()) {
            entityManager.remove(existing.get(0));
            return false;
        }

        MessageReactionEntity entity = MessageReactionEntity.builder()
                .messageId(messageId)
                .userId(userId)
                .emoji(emoji)
                .createdAt(Instant.now())
                .build();
        entityManager.persist(entity);
        return true;
    }

    @Override
    public Map<Long, List<StoredReaction>> findReactionsByMessageIds(List<Long> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) {
            return Map.of();
        }
        List<MessageReactionEntity> rows = entityManager.createQuery(
                        "SELECT r FROM MessageReactionEntity r WHERE r.messageId IN :ids",
                        MessageReactionEntity.class
                )
                .setParameter("ids", messageIds)
                .getResultList();

        return rows.stream()
                .map(r -> new StoredReaction(r.getMessageId(), r.getUserId(), r.getEmoji()))
                .collect(Collectors.groupingBy(StoredReaction::messageId));
    }

    private StoredMessage toStored(MessageEntity entity) {
        return new StoredMessage(
                entity.getId(),
                entity.getChannelId(),
                entity.getSenderId(),
                entity.getContent(),
                entity.isEdited(),
                entity.isPinned(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
