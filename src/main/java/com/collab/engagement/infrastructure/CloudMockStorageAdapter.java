package com.collab.engagement.infrastructure;

import com.collab.engagement.domain.FileStoragePort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
@ConditionalOnProperty(name = "engagement.storage.provider", havingValue = "cloud-mock")
public class CloudMockStorageAdapter implements FileStoragePort {
    @Override
    public String store(String objectKey, InputStream content, String contentType) {
        return "https://storage.mock.local/" + objectKey;
    }

    @Override
    public String resolvePublicUrl(String objectKey) {
        return "https://storage.mock.local/" + objectKey;
    }
}
