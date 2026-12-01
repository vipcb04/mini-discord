package com.collab.workspace.api;

import com.collab.workspace.application.CreateInviteUseCase;
import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.application.GetServerInvitesUseCase;
import com.collab.workspace.application.JoinServerByInviteUseCase;
import com.collab.workspace.domain.invite.InviteCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@Validated
public class InviteController {
    private final CreateInviteUseCase createInvite;
    private final JoinServerByInviteUseCase joinByInvite;
    private final GetServerInvitesUseCase getServerInvites;

    public InviteController(
            CreateInviteUseCase createInvite,
            JoinServerByInviteUseCase joinByInvite,
            GetServerInvitesUseCase getServerInvites
    ) {
        this.createInvite = createInvite;
        this.joinByInvite = joinByInvite;
        this.getServerInvites = getServerInvites;
    }

    @PostMapping("/api/servers/{serverId}/invites")
    @ResponseStatus(HttpStatus.CREATED)
    public InviteResponse create(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId,
            @Valid @RequestBody CreateInviteRequest request
    ) {
        InviteCode invite = createInvite.execute(
                currentUser.userId(),
                serverId,
                request.expiresAt(),
                request.maxUses()
        );
        return InviteResponse.from(invite);
    }

    @PostMapping("/api/invites/{code}/join")
    public JoinResponse join(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable("code") String code
    ) {
        JoinServerByInviteUseCase.JoinResult result = joinByInvite.execute(currentUser.userId(), code);
        return new JoinResponse(result.serverId(), result.userId());
    }

    @GetMapping("/api/servers/{serverId}/invites")
    public List<InviteResponse> list(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId
    ) {
        return getServerInvites.execute(currentUser.userId(), serverId).stream()
                .map(InviteResponse::from)
                .toList();
    }

    public record CreateInviteRequest(
            @Future Instant expiresAt,
            @Min(1) Integer maxUses
    ) {
    }

    public record InviteResponse(
            String code,
            Long serverId,
            Long createdBy,
            Instant expiresAt,
            Integer maxUses,
            int usedCount
    ) {
        private static InviteResponse from(InviteCode invite) {
            return new InviteResponse(
                    invite.code(),
                    invite.serverId(),
                    invite.createdBy(),
                    invite.expiresAt(),
                    invite.maxUses(),
                    invite.usedCount()
            );
        }
    }

    public record JoinResponse(Long serverId, Long userId) {
    }
}
