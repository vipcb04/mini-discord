package com.collab.engagement.api;

import com.collab.engagement.application.PresenceService;
import com.collab.shared.kernel.ApiResponse;
import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.PermissionQueryPort;
import com.collab.workspace.application.WorkspaceQueryPort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequestMapping("/api/presence")
public class PresenceController {
    private final PresenceService presenceService;
    private final WorkspaceQueryPort workspaceQuery;
    private final PermissionQueryPort permissionQuery;

    public PresenceController(
            PresenceService presenceService,
            WorkspaceQueryPort workspaceQuery,
            PermissionQueryPort permissionQuery) {
        this.presenceService = presenceService;
        this.workspaceQuery = workspaceQuery;
        this.permissionQuery = permissionQuery;
    }

    public record PresenceRequest(String status) {}
    public record ActiveChannelRequest(Long channelId) {}
    public record PresenceResponse(String userId, String status) {}
    public record MemberPresenceResponse(
            String userId,
            String displayName,
            String status,
            String activeChannelId) {}

    @PutMapping("/{userId}")
    public ApiResponse<PresenceResponse> heartbeat(
            @PathVariable Long userId,
            @RequestBody PresenceRequest request,
            Principal principal) {
        requireSelf(userId, principal);
        PresenceService.PresenceView presence = presenceService.heartbeat(userId, request.status());
        return ApiResponse.ok(new PresenceResponse(presence.userId().toString(), presence.status()));
    }

    @GetMapping("/{userId}")
    public ApiResponse<PresenceResponse> get(@PathVariable Long userId, Principal principal) {
        requireAuthenticated(principal);
        PresenceService.PresenceView presence = presenceService.getPresence(userId);
        return ApiResponse.ok(new PresenceResponse(presence.userId().toString(), presence.status()));
    }

    @DeleteMapping("/{userId}")
    public ApiResponse<Void> offline(@PathVariable Long userId, Principal principal) {
        requireSelf(userId, principal);
        presenceService.markOffline(userId);
        return ApiResponse.ok("Offline.", null);
    }

    @GetMapping("/servers/{serverId}")
    public ApiResponse<java.util.List<MemberPresenceResponse>> getServerPresence(
            @PathVariable Long serverId,
            Principal principal) {
        Long requesterId = requireAuthenticated(principal);
        if (!workspaceQuery.isServerMember(serverId, requesterId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không thuộc server này.");
        }
        return ApiResponse.ok(presenceService.getServerPresence(serverId).stream()
                .map(member -> new MemberPresenceResponse(
                        member.userId().toString(),
                        member.displayName(),
                        member.status(),
                        member.activeChannelId()))
                .toList());
    }

    @PutMapping("/{userId}/active-channel")
    public ApiResponse<Void> setActiveChannel(
            @PathVariable Long userId,
            @RequestBody ActiveChannelRequest request,
            Principal principal) {
        requireSelf(userId, principal);
        if (request.channelId() == null
                || !permissionQuery.hasPermission(userId, request.channelId(), PermissionBit.VIEW_CHANNEL)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Bạn không có quyền truy cập kênh này.");
        }
        presenceService.setActiveChannel(userId, request.channelId());
        presenceService.clearChannelUnread(userId, request.channelId());
        return ApiResponse.ok(null);
    }

    @GetMapping("/notifications")
    public ApiResponse<PresenceService.NotificationSummary> getNotificationSummary(
            Principal principal) {
        return ApiResponse.ok(presenceService.getNotificationSummary(requireAuthenticated(principal)));
    }

    @PostMapping("/notifications/read")
    public ApiResponse<Void> clearMentionCount(Principal principal) {
        presenceService.clearMentionCount(requireAuthenticated(principal));
        return ApiResponse.ok(null);
    }

    private static Long requireSelf(Long userId, Principal principal) {
        Long requesterId = requireAuthenticated(principal);
        if (!requesterId.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ có thể cập nhật presence của chính bạn.");
        }
        return requesterId;
    }

    private static Long requireAuthenticated(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        try {
            return Long.parseLong(principal.getName());
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Danh tính người dùng không hợp lệ.");
        }
    }
}
