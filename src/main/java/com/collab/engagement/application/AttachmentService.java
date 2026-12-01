package com.collab.engagement.application;

import com.collab.engagement.application.port.FileAttachmentPort;
import com.collab.engagement.domain.FileStoragePort;
import com.collab.engagement.infrastructure.persistence.AttachmentEntity;
import com.collab.engagement.infrastructure.persistence.AttachmentJpaRepository;
import com.collab.shared.kernel.SnowflakeIdGenerator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AttachmentService implements FileAttachmentPort {
    private static final long MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;
    private static final Map<String, String> MIME_EXTENSIONS = Map.ofEntries(
            Map.entry("image/jpeg", ".jpg"),
            Map.entry("image/png", ".png"),
            Map.entry("image/gif", ".gif"),
            Map.entry("image/webp", ".webp"),
            Map.entry("application/pdf", ".pdf"),
            Map.entry("text/plain", ".txt"),
            Map.entry("text/markdown", ".md"),
            Map.entry("text/csv", ".csv"),
            Map.entry("application/json", ".json"),
            Map.entry("application/msword", ".doc"),
            Map.entry("application/vnd.openxmlformats-officedocument.wordprocessingml.document", ".docx"),
            Map.entry("application/vnd.ms-excel", ".xls"),
            Map.entry("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ".xlsx"),
            Map.entry("application/vnd.ms-powerpoint", ".ppt"),
            Map.entry("application/vnd.openxmlformats-officedocument.presentationml.presentation", ".pptx"),
            Map.entry("application/zip", ".zip"),
            Map.entry("application/x-zip-compressed", ".zip"),
            Map.entry("application/vnd.rar", ".rar"),
            Map.entry("application/x-rar-compressed", ".rar"),
            Map.entry("application/x-7z-compressed", ".7z"),
            Map.entry("audio/mpeg", ".mp3"),
            Map.entry("audio/wav", ".wav"),
            Map.entry("video/mp4", ".mp4"),
            Map.entry("video/webm", ".webm")
    );
    private static final java.util.Set<String> ALLOWED_EXTENSIONS = java.util.Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".webp",
            ".pdf", ".txt", ".md", ".csv", ".json",
            ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx",
            ".zip", ".rar", ".7z",
            ".mp3", ".wav", ".mp4", ".webm"
    );

    private final AttachmentJpaRepository attachments;
    private final FileStoragePort storage;
    private final SnowflakeIdGenerator ids;
    private final JdbcTemplate jdbcTemplate;

    public AttachmentService(
            AttachmentJpaRepository attachments,
            FileStoragePort storage,
            SnowflakeIdGenerator ids,
            JdbcTemplate jdbcTemplate
    ) {
        this.attachments = attachments;
        this.storage = storage;
        this.ids = ids;
        this.jdbcTemplate = jdbcTemplate;
    }

    public UploadedAttachment uploadAvatar(Long uploaderId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Chưa chọn ảnh đại diện.");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("Ảnh đại diện không được vượt quá 5 MB.");
        }
        String rawContentType = file.getContentType();
        String contentType = (rawContentType == null || rawContentType.isBlank())
                ? ""
                : rawContentType.toLowerCase(Locale.ROOT);
        String ext = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            default -> null;
        };
        if (ext == null) {
            throw new IllegalArgumentException("Ảnh đại diện chỉ chấp nhận định dạng JPEG, PNG, GIF hoặc WebP.");
        }
        String key = "avatar-" + uploaderId + "-" + UUID.randomUUID() + ext;
        String publicUrl;
        try {
            publicUrl = storage.store(key, file.getInputStream(), contentType);
        } catch (IOException e) {
            throw new IllegalStateException("Không thể lưu ảnh đại diện.", e);
        }
        return new UploadedAttachment(ids.nextId(), safeFileName(file.getOriginalFilename()), contentType, publicUrl);
    }

    public UploadedAttachment upload(Long uploaderId, Long channelId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Chưa chọn tệp để tải lên.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Tệp đính kèm không được vượt quá 10 MB.");
        }
        String rawContentType = file.getContentType();
        String contentType = (rawContentType == null || rawContentType.isBlank())
                ? "application/octet-stream"
                : rawContentType.toLowerCase(Locale.ROOT);
        String originalName = safeFileName(file.getOriginalFilename());
        String extension = resolveExtension(contentType, originalName);
        if (extension == null) {
            throw new IllegalArgumentException(
                    "Định dạng tệp không được hỗ trợ. Hỗ trợ: ảnh, PDF, Word, Excel, PowerPoint, TXT, CSV, ZIP/RAR, MP3/MP4."
            );
        }

        String key = UUID.randomUUID() + extension;
        String publicUrl;
        try {
            publicUrl = storage.store(key, file.getInputStream(), contentType);
        } catch (IOException e) {
            throw new IllegalStateException("Không thể đọc nội dung tệp đã tải lên.", e);
        }

        long id = ids.nextId();
        AttachmentEntity attachment = AttachmentEntity.builder()
                .id(id)
                .uploaderId(uploaderId)
                .channelId(channelId)
                .fileName(originalName)
                .contentType(contentType)
                .storageKey(key)
                .createdAt(java.time.Instant.now())
                .build();
        attachments.save(attachment);
        return new UploadedAttachment(id, attachment.getFileName(), contentType, publicUrl);
    }

    private String resolveExtension(String contentType, String fileName) {
        String fromMime = MIME_EXTENSIONS.get(contentType);
        if (fromMime != null) {
            return fromMime;
        }
        int dotIdx = fileName.lastIndexOf('.');
        if (dotIdx >= 0 && dotIdx < fileName.length() - 1) {
            String ext = fileName.substring(dotIdx).toLowerCase(Locale.ROOT);
            if (ALLOWED_EXTENSIONS.contains(ext)) {
                return ext;
            }
        }
        return null;
    }

    public void linkToMessage(Long attachmentId, Long messageId, Long userId) {
        AttachmentEntity attachment = attachments.findById(attachmentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tệp đính kèm."));
        if (!attachment.getUploaderId().equals(userId)) {
            throw new IllegalArgumentException("Bạn không sở hữu tệp đính kèm này.");
        }
        Long messageSender = jdbcTemplate.query(
                "SELECT sender_id FROM messaging_core.messages WHERE id = ? AND channel_id = ?",
                result -> result.next() ? result.getLong(1) : null,
                messageId,
                attachment.getChannelId()
        );
        if (!userId.equals(messageSender)) {
            throw new IllegalArgumentException("Chỉ có thể đính kèm ảnh vào tin nhắn của bạn trong cùng kênh.");
        }
        attachment.setMessageId(messageId);
        attachments.save(attachment);
    }

    @Override
    public List<AttachmentMeta> validateAttachments(List<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return List.of();
        }
        List<Long> distinctIds = fileIds.stream().distinct().toList();
        List<AttachmentEntity> found = attachments.findAllById(distinctIds);
        if (found.size() != distinctIds.size()) {
            throw new IllegalArgumentException("Một hoặc nhiều tệp đính kèm không tồn tại.");
        }
        Map<Long, AttachmentEntity> byId = new HashMap<>();
        found.forEach(attachment -> byId.put(attachment.getId(), attachment));
        List<AttachmentMeta> result = new ArrayList<>();
        for (Long fileId : fileIds) {
            AttachmentEntity attachment = byId.get(fileId);
            result.add(new AttachmentMeta(
                    attachment.getId(),
                    attachment.getFileName(),
                    attachment.getContentType(),
                    storage.resolvePublicUrl(attachment.getStorageKey())
            ));
        }
        return List.copyOf(result);
    }

    private String safeFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "image";
        }
        String name = originalName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "").trim();
        return name.isBlank() ? "image" : name.substring(0, Math.min(name.length(), 255));
    }

    public record UploadedAttachment(Long id, String fileName, String contentType, String publicUrl) {}
}
