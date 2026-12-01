package com.collab.messaging.infrastructure.persistence;

import com.collab.messaging.application.port.DmRepositoryPort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class DmRepositoryAdapter implements DmRepositoryPort {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public DmConversation findOrCreate(Long idIfCreated, Long userOneId, Long userTwoId, Instant now) {
        long userA = Math.min(userOneId, userTwoId);
        long userB = Math.max(userOneId, userTwoId);

        List<DmConversationEntity> existing = entityManager.createQuery(
                        "SELECT d FROM DmConversationEntity d WHERE d.userAId = :a AND d.userBId = :b",
                        DmConversationEntity.class
                )
                .setParameter("a", userA)
                .setParameter("b", userB)
                .setMaxResults(1)
                .getResultList();

        if (!existing.isEmpty()) {
            return toDomain(existing.get(0));
        }

        DmConversationEntity created = DmConversationEntity.builder()
                .id(idIfCreated)
                .userAId(userA)
                .userBId(userB)
                .createdAt(now)
                .build();
        entityManager.persist(created);
        return toDomain(created);
    }

    @Override
    public Optional<DmConversation> findById(Long dmChannelId) {
        return Optional.ofNullable(entityManager.find(DmConversationEntity.class, dmChannelId))
                .map(this::toDomain);
    }

    @Override
    public List<DmConversation> findByParticipant(Long userId) {
        return entityManager.createQuery(
                        "SELECT d FROM DmConversationEntity d WHERE d.userAId = :u OR d.userBId = :u ORDER BY d.createdAt DESC",
                        DmConversationEntity.class
                )
                .setParameter("u", userId)
                .getResultList()
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private DmConversation toDomain(DmConversationEntity entity) {
        return new DmConversation(entity.getId(), entity.getUserAId(), entity.getUserBId(), entity.getCreatedAt());
    }
}
