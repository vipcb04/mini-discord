package com.collab.messaging.api;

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

/**
 * REST Controller for Messaging Core (CQRS Command + Query endpoints).
 * Extracts userId from standard java.security.Principal to preserve strict module boundaries.
 */
@RestController
@RequestMapping("/api/channels/{channelId}/messages")
public class MessageController {

    private final MessageCommandService commandService;
    private final MessageQueryService queryService;

    public MessageController(MessageCommandService commandService, MessageQueryService queryService) {
        this.commandService = commandService;
        this.queryService = queryService;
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
        return ApiResponse.ok(MessageDtos.CursorPageResponse.from(page));
    }

    @GetMapping("/pinned")
    public ApiResponse<List<MessageDtos.MessageResponse>> getPinned(
            @PathVariable Long channelId,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        List<MessageDtos.MessageResponse> pinned = queryService.getPinnedMessages(channelId, userId).stream()
                .map(MessageDtos.MessageResponse::from)
                .toList();
        return ApiResponse.ok(pinned);
    }

    @PostMapping("/{messageId}/pin")
    public ApiResponse<MessageDtos.MessageResponse> togglePin(
            @PathVariable Long channelId,
            @PathVariable Long messageId,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        Message updated = commandService.togglePin(channelId, messageId, userId);
        return ApiResponse.ok(MessageDtos.MessageResponse.from(updated));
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
                commandService.sendOrExecuteCommand(channelId, userId, request.content());
        if (outcome.isCommand()) {
            return ApiResponse.ok(outcome.commandNotice(), new MessageDtos.SendMessageResponse(true, null, outcome.commandNotice()));
        }
        return ApiResponse.ok(new MessageDtos.SendMessageResponse(false, MessageDtos.MessageResponse.from(outcome.message()), null));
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
        return ApiResponse.ok(MessageDtos.MessageResponse.from(updated));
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

    @PostMapping("/typing")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendTyping(
            @PathVariable Long channelId,
            @RequestBody(required = false) java.util.Map<String, String> body,
            Principal principal
    ) {
        Long userId = requireUserId(principal);
        String displayName = body != null ? body.get("displayName") : null;
        commandService.broadcastTyping(channelId, userId, displayName);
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
