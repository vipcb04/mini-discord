package com.collab.workspace.application;

import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import com.collab.workspace.domain.server.Server;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class GetServerMembersUseCase {

    private final ServerRepositoryPort servers;
    private final MemberRepositoryPort members;
    private final UserRepositoryPort users;

    public GetServerMembersUseCase(
            ServerRepositoryPort servers,
            MemberRepositoryPort members,
            UserRepositoryPort users
    ) {
        this.servers = servers;
        this.members = members;
        this.users = users;
    }

    public List<ServerMemberProfile> execute(Long requesterId, Long serverId) {
        if (!members.existsMember(serverId, requesterId)) {
            throw new ForbiddenOperationException();
        }
        Server server = servers.findById(serverId)
                .orElseThrow(() -> new WorkspaceResourceNotFoundException("Server", serverId));

        List<Long> userIds = members.findMemberUserIds(serverId);
        List<ServerMemberProfile> profiles = new ArrayList<>(userIds.size());
        for (Long userId : userIds) {
            users.findById(userId).ifPresent(user -> {
                var rolePerms = members.findRolePermissions(serverId, userId);
                long combinedMask = rolePerms.stream()
                        .mapToLong(rp -> rp.permissions())
                        .reduce(0L, (a, b) -> a | b);
                List<Long> roleIds = rolePerms.stream()
                        .map(rp -> rp.roleId())
                        .distinct()
                        .toList();
                boolean isOwner = userId.equals(server.ownerId());
                boolean isAdmin = isOwner || PermissionCalculator.has(combinedMask, PermissionBit.ADMIN);
                boolean isMod = !isAdmin && PermissionCalculator.has(combinedMask, PermissionBit.MANAGE_MESSAGES);
                String roleName = isOwner ? "Owner" : (isAdmin ? "Admin" : (isMod ? "Mod" : "Member"));
                profiles.add(new ServerMemberProfile(
                        user.id(),
                        user.displayName(),
                        user.avatarUrl(),
                        roleName,
                        isAdmin,
                        isOwner,
                        roleIds
                ));
            });
        }
        return profiles;
    }

    public record ServerMemberProfile(
            Long userId,
            String displayName,
            String avatarUrl,
            String roleName,
            boolean admin,
            boolean owner,
            List<Long> roleIds
    ) {}
}
