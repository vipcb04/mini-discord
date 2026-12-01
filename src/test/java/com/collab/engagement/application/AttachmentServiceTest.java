package com.collab.engagement.application;

import com.collab.engagement.domain.FileStoragePort;
import com.collab.engagement.application.port.FileAttachmentPort;
import com.collab.engagement.infrastructure.persistence.AttachmentEntity;
import com.collab.engagement.infrastructure.persistence.AttachmentRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AttachmentServiceTest {
    @Test
    void onlyUploaderCanAttachTheirUploadedFile() {
        FileStoragePort storage = mock(FileStoragePort.class);
        AttachmentRepository repository = mock(AttachmentRepository.class);
        AttachmentService service = new AttachmentService(storage, repository);
        AttachmentEntity file = AttachmentEntity.builder()
                .id(25L)
                .uploaderId(10L)
                .fileName("image.png")
                .contentType("image/png")
                .storageKey("25-image.png")
                .createdAt(Instant.now())
                .build();
        when(repository.findByIdInAndUploaderId(List.of(25L), 10L)).thenReturn(List.of(file));
        when(storage.resolvePublicUrl("25-image.png")).thenReturn("/uploads/25-image.png");

        assertThat(service.validateOwnedAttachments(10L, List.of(25L)))
                .containsExactly(new FileAttachmentPort.AttachmentMeta(
                        25L, "image.png", "image/png", "/uploads/25-image.png"));
        assertThat(service.validateOwnedAttachments(11L, List.of(25L))).isEmpty();
        verify(repository).findByIdInAndUploaderId(List.of(25L), 11L);
    }
}
