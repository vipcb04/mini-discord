package com.collab.engagement.api;

import com.collab.engagement.application.MessageSearchService;
import com.collab.engagement.application.port.MessageSearchPort;
import com.collab.shared.kernel.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/engagement/search")
public class MessageSearchController {
    private final MessageSearchService searchService;

    public MessageSearchController(MessageSearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/messages")
    public ApiResponse<List<MessageSearchPort.SearchResult>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long senderId,
            @RequestParam Long channelId,
            @RequestParam(required = false) Boolean hasAttachments,
            Principal principal
    ) {
        if (principal == null || principal.getName() == null) {
            throw new IllegalArgumentException("Vui lòng đăng nhập.");
        }
        return ApiResponse.ok(searchService.search(
                Long.valueOf(principal.getName()), q, senderId, channelId, hasAttachments
        ));
    }
}
