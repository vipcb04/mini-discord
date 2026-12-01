package com.collab.engagement.api;

import com.collab.engagement.application.PresenceService;
import com.collab.engagement.domain.PresenceStatus;
import com.collab.shared.kernel.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/engagement/presence")
public class PresenceController {
    private final PresenceService presenceService;

    public PresenceController(PresenceService presenceService) {
        this.presenceService = presenceService;
    }

    @PostMapping("/heartbeat")
    public ApiResponse<Void> heartbeat(
            @Valid @RequestBody HeartbeatRequest request,
            Principal principal
    ) {
        presenceService.heartbeat(userId(principal), request.status(), request.channelId());
        return ApiResponse.ok("Đã cập nhật trạng thái.", null);
    }

    @GetMapping
    public ApiResponse<List<PresenceService.PresenceSnapshot>> list() {
        return ApiResponse.ok(presenceService.listKnownUsers());
    }

    private Long userId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new IllegalArgumentException("Vui lòng đăng nhập.");
        }
        return Long.valueOf(principal.getName());
    }

    public record HeartbeatRequest(
            @NotNull PresenceStatus status,
            Long channelId
    ) {}
}
