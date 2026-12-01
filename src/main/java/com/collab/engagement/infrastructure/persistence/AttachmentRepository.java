package com.collab.engagement.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AttachmentRepository extends JpaRepository<AttachmentEntity, Long> {
    List<AttachmentEntity> findByIdIn(Collection<Long> ids);

    List<AttachmentEntity> findByIdInAndUploaderId(Collection<Long> ids, Long uploaderId);
}
