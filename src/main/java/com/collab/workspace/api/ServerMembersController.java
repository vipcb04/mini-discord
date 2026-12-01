package com.collab.workspace.api;

import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.application.GetServerMembersUseCase;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/servers/{serverId}/members")
public class ServerMembersController {

    private final GetServerMembersUseCase getServerMembers;

    public ServerMembersController(GetServerMembersUseCase getServerMembers) {
        this.getServerMembers = getServerMembers;
    }

    @GetMapping
    public List<MemberProfileResponse> listMembers(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId
    ) {
        return getServerMembers.execute(currentUser.userId(), serverId).stream()
                .map(p -> new MemberProfileResponse(
                        p.userId().toString(),
                        p.displayName(),
                        p.avatarUrl(),
                        p.roleName(),
                        p.admin(),
                        p.owner(),
                        p.roleIds().stream().map(Object::toString).toList()
                ))
                .toList();
    }

    public record MemberProfileResponse(
            String userId,
            String displayName,
            String avatarUrl,
            String roleName,
            boolean admin,
            boolean owner,
            List<String> roleIds
    ) {}
}
