package com.collab.engagement.application;

import com.collab.engagement.application.port.FileAttachmentPort;
import com.collab.engagement.domain.FileStoragePort;
import com.collab.engagement.infrastructure.persistence.AttachmentEntity;
import com.collab.engagement.infrastructure.persistence.AttachmentRepository;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AttachmentService implements FileAttachmentPort {
    private final FileStoragePort storage;
    private final AttachmentRepository repository;

    public AttachmentService(FileStoragePort storage, AttachmentRepository repository) {
        this.storage = storage;
        this.repository = repository;
    }

    public AttachmentMeta store(Long uploaderId, String fileName, String contentType, InputStream content) {
        long id = UUID.randomUUID().getMostSignificantBits() & Long.MAX_VALUE;
        String objectKey = id + "-" + fileName.replaceAll("[^A-Za-z0-9._-]", "_");
        String publicUrl = storage.store(objectKey, content, contentType);
        AttachmentEntity entity = AttachmentEntity.builder()
                .id(id).uploaderId(uploaderId).fileName(fileName).contentType(contentType)
                .storageKey(objectKey).createdAt(Instant.now()).build();
        repository.save(entity);
        return new AttachmentMeta(id, fileName, contentType, publicUrl);
    }

    @Override
    public List<AttachmentMeta> validateAttachments(List<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) return List.of();
        return toMetadata(repository.findByIdIn(fileIds));
    }

    @Override
    public List<AttachmentMeta> validateOwnedAttachments(Long uploaderId, List<Long> fileIds) {
        if (uploaderId == null || fileIds == null || fileIds.isEmpty()) return List.of();
        return toMetadata(repository.findByIdInAndUploaderId(fileIds, uploaderId));
    }

    private List<AttachmentMeta> toMetadata(List<AttachmentEntity> entities) {
        return entities.stream()
                .map(entity -> new AttachmentMeta(entity.getId(), entity.getFileName(),
                        entity.getContentType(), storage.resolvePublicUrl(entity.getStorageKey())))
                .toList();
    }
}
