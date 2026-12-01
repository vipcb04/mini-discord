package com.collab.engagement.api;

import com.collab.engagement.application.MessageSearchService;
import com.collab.engagement.domain.search.MessageSearchSpecification;
import com.collab.shared.kernel.ApiResponse;
import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.PermissionQueryPort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/search/messages")
public class SearchController {
    private final MessageSearchService searchService;
    private final PermissionQueryPort permissionQuery;

    public SearchController(MessageSearchService searchService, PermissionQueryPort permissionQuery) {
        this.searchService = searchService;
        this.permissionQuery = permissionQuery;
    }

    public record SearchResultResponse(
            String id,
            String channelId,
            String senderId,
            String content,
            boolean hasAttachment) {}

    @GetMapping
    public ApiResponse<List<SearchResultResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long senderId,
            @RequestParam Long channelId,
            @RequestParam(defaultValue = "false") boolean withAttachment,
            Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        Long userId;
        try {
            userId = Long.parseLong(principal.getName());
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Danh tính người dùng không hợp lệ.");
        }
        if (keyword == null || keyword.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nhập từ khóa tìm kiếm.");
        }
        if (!permissionQuery.hasPermission(userId, channelId, PermissionBit.VIEW_CHANNEL)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền tìm kiếm trong kênh này.");
        }
        var spec = new MessageSearchSpecification(keyword, senderId, channelId, withAttachment);
        return ApiResponse.ok(searchService.search(spec).stream()
                .map(message -> new SearchResultResponse(
                        message.id().toString(),
                        message.channelId().toString(),
                        message.senderId().toString(),
                        message.content(),
                        message.hasAttachment()))
                .toList());
    }
}
