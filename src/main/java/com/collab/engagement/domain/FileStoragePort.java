package com.collab.engagement.domain;

import java.io.InputStream;

/**
 * [HEXAGONAL PORT + GoF ADAPTER PATTERN - Owned by Member 3]
 * Decouples domain from storage backend (LocalFileStorageAdapter vs CloudMockStorageAdapter).
 */
public interface FileStoragePort {
    String store(String objectKey, InputStream content, String contentType);
    String resolvePublicUrl(String objectKey);
}
