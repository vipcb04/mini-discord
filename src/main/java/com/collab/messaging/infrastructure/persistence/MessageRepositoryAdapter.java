package com.collab.messaging.infrastructure.persistence;

import com.collab.messaging.application.port.MessageRepositoryPort;
import com.collab.messaging.application.port.MessageSearchQueryPort;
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
public class MessageRepositoryAdapter implements MessageRepositoryPort, MessageSearchQueryPort {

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
                    .createdAt(message.createdAt())
                    .updatedAt(message.updatedAt())
                    .build();
            entityManager.persist(entity);
            return toStored(entity);
        }
        existing.setContent(message.content());
        existing.setEdited(message.edited());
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
    public void deleteById(Long messageId) {
        entityManager.createQuery("DELETE FROM MessageAttachmentEntity a WHERE a.messageId = :messageId")
                .setParameter("messageId", messageId)
                .executeUpdate();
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
        entityManager.createQuery("DELETE FROM MessageAttachmentEntity a WHERE a.messageId IN :ids")
                .setParameter("ids", idsToDelete)
                .executeUpdate();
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

    @Override
    public void attachFiles(Long messageId, List<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) return;
        List<Long> existing = entityManager.createQuery(
                        "SELECT a.fileId FROM MessageAttachmentEntity a WHERE a.messageId = :messageId AND a.fileId IN :fileIds",
                        Long.class)
                .setParameter("messageId", messageId)
                .setParameter("fileIds", fileIds)
                .getResultList();
        for (Long fileId : fileIds) {
            if (!existing.contains(fileId)) {
                entityManager.persist(MessageAttachmentEntity.builder()
                        .messageId(messageId)
                        .fileId(fileId)
                        .build());
            }
        }
    }

    @Override
    public Map<Long, List<Long>> findFileIdsByMessageIds(List<Long> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) return Map.of();
        return entityManager.createQuery(
                        "SELECT a FROM MessageAttachmentEntity a WHERE a.messageId IN :ids ORDER BY a.id",
                        MessageAttachmentEntity.class)
                .setParameter("ids", messageIds)
                .getResultList()
                .stream()
                .collect(Collectors.groupingBy(
                        MessageAttachmentEntity::getMessageId,
                        Collectors.mapping(MessageAttachmentEntity::getFileId, Collectors.toList())));
    }

    @Override
    public List<MessageSearchQueryPort.SearchResult> search(
            String keyword,
            Long senderId,
            Long channelId,
            boolean withAttachment,
            int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT m.id, m.channel_id, m.sender_id, m.content, m.created_at,
                       EXISTS (SELECT 1 FROM messaging_core.message_attachments a WHERE a.message_id = m.id) AS has_attachment
                FROM messaging_core.messages m
                WHERE MATCH(m.content) AGAINST (:keyword IN NATURAL LANGUAGE MODE)
                """);
        if (senderId != null) sql.append(" AND m.sender_id = :senderId");
        if (channelId != null) sql.append(" AND m.channel_id = :channelId");
        if (withAttachment) {
            sql.append(" AND EXISTS (SELECT 1 FROM messaging_core.message_attachments a WHERE a.message_id = m.id)");
        }
        sql.append(" ORDER BY m.id DESC LIMIT :limit");

        var query = entityManager.createNativeQuery(sql.toString())
                .setParameter("keyword", keyword.trim())
                .setParameter("limit", Math.min(Math.max(limit, 1), 100));
        if (senderId != null) query.setParameter("senderId", senderId);
        if (channelId != null) query.setParameter("channelId", channelId);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = query.getResultList();
        return rows.stream()
                .map(row -> new MessageSearchQueryPort.SearchResult(
                        ((Number) row[0]).longValue(),
                        ((Number) row[1]).longValue(),
                        ((Number) row[2]).longValue(),
                        (String) row[3],
                        ((java.sql.Timestamp) row[4]).toInstant(),
                        Boolean.TRUE.equals(row[5]) || "1".equals(String.valueOf(row[5]))))
                .toList();
    }

    private StoredMessage toStored(MessageEntity entity) {
        return new StoredMessage(
                entity.getId(),
                entity.getChannelId(),
                entity.getSenderId(),
                entity.getContent(),
                entity.isEdited(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
