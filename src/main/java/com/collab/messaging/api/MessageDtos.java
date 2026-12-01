package com.collab.messaging.api;

import com.collab.messaging.application.MessageQueryService;
import com.collab.messaging.domain.Message;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * REST & WebSocket DTOs for Messaging module.
 * All 64-bit Snowflake IDs are serialized as Strings to avoid JavaScript Number precision loss (> 2^53 - 1).
 */
public final class MessageDtos {

    private MessageDtos() {}

    public record SendMessageRequest(
            @NotBlank(message = "Nội dung tin nhắn không được để trống")
            @Size(max = 2000, message = "Tin nhắn tối đa 2000 ký tự")
            String content
    ) {}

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
            boolean pinned,
            Instant createdAt,
            Instant updatedAt,
            List<ReactionDto> reactions
    ) {
        public static MessageResponse from(Message message) {
            return new MessageResponse(
                    message.id().toString(),
                    message.channelId().toString(),
                    message.senderId().toString(),
                    message.rawContent(),
                    message.renderedContent(),
                    message.edited(),
                    message.pinned(),
                    message.createdAt(),
                    message.updatedAt(),
                    message.reactions().stream()
                            .map(r -> new ReactionDto(r.emoji(), r.count(), r.reactedByMe()))
                            .toList()
            );
        }
    }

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
        public static CursorPageResponse from(MessageQueryService.CursorMessagePage page) {
            return new CursorPageResponse(
                    page.messages().stream().map(MessageResponse::from).toList(),
                    page.nextCursor() != null ? page.nextCursor().toString() : null,
                    page.hasMore()
            );
        }
    }
}
