package com.collab.engagement.application.port;

import java.util.List;

/**
 * [PUBLIC PORT - Owned by Member 3]
 * Validates attachment IDs for Module 2 when sending messages with images/files.
 */
public interface FileAttachmentPort {

    List<AttachmentMeta> validateAttachments(List<Long> fileIds);

    List<AttachmentMeta> validateOwnedAttachments(Long uploaderId, List<Long> fileIds);

    record AttachmentMeta(
            Long fileId,
            String fileName,
            String contentType,
            String publicUrl
    ) {}
}
