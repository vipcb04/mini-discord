package com.collab.messaging.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DmRepositoryPort {

    DmConversation findOrCreate(Long idIfCreated, Long userOneId, Long userTwoId, Instant now);

    Optional<DmConversation> findById(Long dmChannelId);

    List<DmConversation> findByParticipant(Long userId);

    record DmConversation(Long id, Long userAId, Long userBId, Instant createdAt) {
        public boolean hasParticipant(Long userId) {
            return userAId.equals(userId) || userBId.equals(userId);
        }

        public Long peerOf(Long userId) {
            return userAId.equals(userId) ? userBId : userAId;
        }
    }
}
