package com.collab.engagement.infrastructure;

import com.collab.engagement.domain.FileStoragePort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * [GoF ADAPTER PATTERN - Local Filesystem Implementation for Member 3]
 * Active when `engagement.storage.provider=local` (no MinIO container needed!).
 */
@Component
@ConditionalOnProperty(name = "engagement.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageAdapter implements FileStoragePort {

    private final Path rootDir;

    public LocalFileStorageAdapter(@Value("${engagement.storage.local-dir:./uploads}") String localDir) {
        this.rootDir = Path.of(localDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(String objectKey, InputStream content, String contentType) {
        try {
            Files.createDirectories(rootDir);
            Path target = rootDir.resolve(objectKey).normalize();
            if (!target.startsWith(rootDir)) {
                throw new IllegalArgumentException("Invalid storage key");
            }
            Files.createDirectories(target.getParent());
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
            return resolvePublicUrl(objectKey);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store file locally: " + objectKey, e);
        }
    }

    @Override
    public String resolvePublicUrl(String objectKey) {
        return "/uploads/" + objectKey;
    }
}
