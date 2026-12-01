package com.collab.messaging.api;

import com.collab.engagement.application.port.FileAttachmentPort;
import com.collab.messaging.application.MessageCommandService;
import com.collab.messaging.application.MessageQueryService;
import com.collab.messaging.domain.Message;
import com.collab.messaging.domain.MessagingDomainException;
import com.collab.shared.kernel.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST Controller for Messaging Core (CQRS Command + Query endpoints).
 * Extracts userId from standard java.security.Principal to preserve strict module boundaries.
 */
@RestController
@RequestMapping("/api/channels/{channelId}/messages")
public class MessageController {

    private final MessageCommandService commandService;
    private final MessageQueryService queryService;
    private final FileAttachmentPort fileAttachmentPort;

    public MessageController(
            MessageCommandService commandService,
            MessageQueryService queryService,
            FileAttachmentPort fileAttachmentPort) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.fileAttachmentPort = fileAttachmentPort;
    }

    @GetMapping
    public ApiResponse<MessageDtos.CursorPageResponse> getHistory(
            @PathVariable Long channelId,
            @RequestParam(required = false) Long beforeId,
            @RequestParam(required = false) Integer limit,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        MessageQueryService.CursorMessagePage page = queryService.getChannelHistory(channelId, userId, beforeId, limit);
        List<Long> fileIds = page.messages().stream()
                .flatMap(message -> message.attachmentIds().stream())
                .distinct()
                .toList();
        Map<Long, FileAttachmentPort.AttachmentMeta> metadata = fileAttachmentPort.validateAttachments(fileIds).stream()
                .collect(Collectors.toMap(FileAttachmentPort.AttachmentMeta::fileId, meta -> meta));
        Map<Long, List<FileAttachmentPort.AttachmentMeta>> attachmentsByMessage = page.messages().stream()
                .collect(Collectors.toMap(
                        Message::id,
                        message -> message.attachmentIds().stream()
                                .map(metadata::get)
                                .filter(java.util.Objects::nonNull)
                                .toList()));
        return ApiResponse.ok(MessageDtos.CursorPageResponse.from(page, attachmentsByMessage));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<MessageDtos.SendMessageResponse> sendMessage(
            @PathVariable Long channelId,
            @Valid @RequestBody MessageDtos.SendMessageRequest request,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        MessageCommandService.SendOutcome outcome =
                commandService.sendOrExecuteCommand(channelId, userId, request.content(), request.attachmentIds());
        if (outcome.isCommand()) {
            return ApiResponse.ok(outcome.commandNotice(), new MessageDtos.SendMessageResponse(true, null, outcome.commandNotice()));
        }
        return ApiResponse.ok(new MessageDtos.SendMessageResponse(
                false,
                MessageDtos.MessageResponse.from(
                        outcome.message(),
                        fileAttachmentPort.validateAttachments(outcome.message().attachmentIds())),
                null));
    }

    @PatchMapping("/{messageId}")
    public ApiResponse<MessageDtos.MessageResponse> editMessage(
            @PathVariable Long channelId,
            @PathVariable Long messageId,
            @Valid @RequestBody MessageDtos.EditMessageRequest request,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        Message updated = commandService.editMessage(channelId, messageId, userId, request.content());
        return ApiResponse.ok(MessageDtos.MessageResponse.from(
                updated, fileAttachmentPort.validateAttachments(updated.attachmentIds())));
    }

    @DeleteMapping("/{messageId}")
    public ApiResponse<Void> deleteMessage(
            @PathVariable Long channelId,
            @PathVariable Long messageId,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        commandService.deleteMessage(channelId, messageId, userId);
        return ApiResponse.ok("Đã xóa tin nhắn.", null);
    }

    @PostMapping("/{messageId}/reactions")
    public ApiResponse<List<MessageDtos.ReactionDto>> toggleReaction(
            @PathVariable Long channelId,
            @PathVariable Long messageId,
            @Valid @RequestBody MessageDtos.ToggleReactionRequest request,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        List<MessageDtos.ReactionDto> summary = commandService
                .toggleReaction(channelId, messageId, userId, request.emoji())
                .stream()
                .map(r -> new MessageDtos.ReactionDto(r.emoji(), r.count(), r.reactedByMe()))
                .toList();
        return ApiResponse.ok(summary);
    }

    private Long requireUserId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new MessagingDomainException("UNAUTHORIZED", "Vui lòng đăng nhập để sử dụng tính năng chat.");
        }
        try {
            return Long.parseLong(principal.getName());
        } catch (NumberFormatException e) {
            throw new MessagingDomainException("UNAUTHORIZED", "Danh tính người dùng không hợp lệ.");
        }
    }
}
