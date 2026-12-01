package com.collab.engagement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttachmentJpaRepository extends JpaRepository<AttachmentEntity, Long> {
    List<AttachmentEntity> findByMessageId(Long messageId);
}
