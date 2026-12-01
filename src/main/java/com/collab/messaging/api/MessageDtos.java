package com.collab.messaging.api;

import com.collab.messaging.application.MessageQueryService;
import com.collab.messaging.domain.Message;
import com.collab.engagement.application.port.FileAttachmentPort;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;
import java.util.List;

/**
 * REST & WebSocket DTOs for Messaging module.
 * All 64-bit Snowflake IDs are serialized as Strings to avoid JavaScript Number precision loss (> 2^53 - 1).
 */
public final class MessageDtos {

    private MessageDtos() {}

    public record SendMessageRequest(
            @Size(max = 2000, message = "Tin nhắn tối đa 2000 ký tự")
            String content,
            @Size(max = 10, message = "Mỗi tin nhắn chỉ được đính kèm tối đa 10 tệp")
            List<Long> attachmentIds
    ) {
        @AssertTrue(message = "Tin nhắn cần có nội dung hoặc tệp đính kèm")
        public boolean isContentOrAttachmentPresent() {
            return (content != null && !content.isBlank()) || (attachmentIds != null && !attachmentIds.isEmpty());
        }
    }

    public record EditMessageRequest(
            @NotBlank(message = "Nội dung tin nhắn không được để trống")
            @Size(max = 2000, message = "Tin nhắn tối đa 2000 ký tự")
            String content
    ) {}

    public record ToggleReactionRequest(
            @NotBlank(message = "Emoji không được để trống")
            String emoji
    ) {}

    public record ReactionDto(String emoji, long count, boolean reactedByMe) {}

    public record MessageResponse(
            String id,
            String channelId,
            String senderId,
            String rawContent,
            String renderedContent,
            boolean edited,
            Instant createdAt,
            Instant updatedAt,
            List<ReactionDto> reactions,
            List<AttachmentDto> attachments
    ) {
        public static MessageResponse from(
                Message message,
                List<FileAttachmentPort.AttachmentMeta> attachments) {
            return new MessageResponse(
                    message.id().toString(),
                    message.channelId().toString(),
                    message.senderId().toString(),
                    message.rawContent(),
                    message.renderedContent(),
                    message.edited(),
                    message.createdAt(),
                    message.updatedAt(),
                    message.reactions().stream()
                            .map(r -> new ReactionDto(r.emoji(), r.count(), r.reactedByMe()))
                            .toList(),
                    attachments.stream()
                            .map(file -> new AttachmentDto(
                                    file.fileId().toString(),
                                    file.fileName(),
                                    file.contentType(),
                                    file.publicUrl()))
                            .toList()
            );
        }
    }

    public record AttachmentDto(String fileId, String fileName, String contentType, String publicUrl) {}

    public record SendMessageResponse(
            boolean isCommand,
            MessageResponse message,
            String commandNotice
    ) {}

    public record CursorPageResponse(
            List<MessageResponse> messages,
            String nextCursor,
            boolean hasMore
    ) {
        public static CursorPageResponse from(
                MessageQueryService.CursorMessagePage page,
                Map<Long, List<FileAttachmentPort.AttachmentMeta>> attachmentsByMessage) {
            return new CursorPageResponse(
                    page.messages().stream()
                            .map(message -> MessageResponse.from(
                                    message,
                                    attachmentsByMessage.getOrDefault(message.id(), List.of())))
                            .toList(),
                    page.nextCursor() != null ? page.nextCursor().toString() : null,
                    page.hasMore()
            );
        }
    }
}
