package com.collab.workspace.api;

import com.collab.workspace.application.AssignRoleUseCase;
import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.application.RevokeRoleUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/servers/{serverId}/members/{memberId}/roles/{roleId}")
public class RoleController {
    private final AssignRoleUseCase assignRole;
    private final RevokeRoleUseCase revokeRole;

    public RoleController(AssignRoleUseCase assignRole, RevokeRoleUseCase revokeRole) {
        this.assignRole = assignRole;
        this.revokeRole = revokeRole;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assign(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId,
            @PathVariable Long memberId,
            @PathVariable Long roleId
    ) {
        assignRole.execute(currentUser.userId(), serverId, memberId, roleId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId,
            @PathVariable Long memberId,
            @PathVariable Long roleId
    ) {
        revokeRole.execute(currentUser.userId(), serverId, memberId, roleId);
    }
}
