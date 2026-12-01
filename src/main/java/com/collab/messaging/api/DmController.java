package com.collab.messaging.api;

import com.collab.messaging.application.DmService;
import com.collab.messaging.application.port.DmRepositoryPort;
import com.collab.messaging.domain.MessagingDomainException;
import com.collab.shared.kernel.ApiResponse;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/dms")
public class DmController {

    private final DmService dmService;

    public DmController(DmService dmService) {
        this.dmService = dmService;
    }

    @GetMapping
    public ApiResponse<List<DmConversationDto>> listMyDms(Principal principal) {
        Long me = requireUserId(principal);
        List<DmConversationDto> items = dmService.listMyDms(me).stream()
                .map(dm -> toDto(dm, me))
                .toList();
        return ApiResponse.ok(items);
    }

    @PostMapping("/{targetUserId}")
    public ApiResponse<DmConversationDto> openOrCreate(
            @PathVariable Long targetUserId,
            Principal principal
    ) {
        Long me = requireUserId(principal);
        DmRepositoryPort.DmConversation dm = dmService.openOrCreateDm(me, targetUserId);
        return ApiResponse.ok(toDto(dm, me));
    }

    private DmConversationDto toDto(DmRepositoryPort.DmConversation dm, Long me) {
        return new DmConversationDto(
                dm.id().toString(),
                dm.peerOf(me).toString(),
                dm.createdAt()
        );
    }

    private Long requireUserId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new MessagingDomainException("UNAUTHORIZED", "Vui lòng đăng nhập.");
        }
        return Long.parseLong(principal.getName());
    }

    public record DmConversationDto(String channelId, String peerUserId, Instant createdAt) {}
}
