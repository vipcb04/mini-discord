package com.collab.workspace.api;

import com.collab.workspace.application.CreateServerUseCase;
import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.application.GetServerRolesUseCase;
import com.collab.workspace.application.GetServerTreeUseCase;
import com.collab.workspace.application.GetUserServersUseCase;
import com.collab.workspace.application.ServerTree;
import com.collab.workspace.domain.channel.ChannelNode;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.server.Server;
import com.collab.workspace.domain.server.ServerRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/servers")
public class ServerController {
    private final CreateServerUseCase createServer;
    private final GetServerTreeUseCase getServerTree;
    private final GetUserServersUseCase getUserServers;
    private final GetServerRolesUseCase getServerRoles;

    public ServerController(
            CreateServerUseCase createServer,
            GetServerTreeUseCase getServerTree,
            GetUserServersUseCase getUserServers,
            GetServerRolesUseCase getServerRoles
    ) {
        this.createServer = createServer;
        this.getServerTree = getServerTree;
        this.getUserServers = getUserServers;
        this.getServerRoles = getServerRoles;
    }

    @PostMapping
    public ServerResponse create(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody CreateServerRequest request
    ) {
        return ServerResponse.from(createServer.execute(currentUser.userId(), request.name()));
    }

    @GetMapping
    public List<ServerMembershipResponse> list(@AuthenticationPrincipal CurrentUser currentUser) {
        return getUserServers.execute(currentUser.userId()).stream()
                .map(server -> new ServerMembershipResponse(
                        server.id(),
                        server.name(),
                        server.ownerId(),
                        server.admin()
                ))
                .toList();
    }

    @GetMapping("/{serverId}/tree")
    public ServerTreeResponse getTree(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId
    ) {
        ServerTree tree = getServerTree.execute(currentUser.userId(), serverId);
        return new ServerTreeResponse(
                tree.server().id(),
                tree.server().name(),
                tree.nodes().stream().map(node -> toView(node, tree.roleOverwrites())).toList()
        );
    }

    @GetMapping("/{serverId}/roles")
    public List<RoleResponse> listRoles(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId
    ) {
        return getServerRoles.execute(currentUser.userId(), serverId).stream()
                .map(RoleResponse::from)
                .toList();
    }

    private static ChannelView toView(ChannelNode node, Map<Long, Map<Long, PermissionOverwrite>> allOverwrites) {
        Long categoryId = node.parent().map(ChannelNode::id).orElse(null);
        Map<Long, PermissionOverwrite> nodeOverwrites = allOverwrites.getOrDefault(node.id(), Map.of());
        PermissionOverwrite visibleOverwrite = node.overwrite();
        Map<Long, PermissionOverwrite> effectiveRoleOverwrites = nodeOverwrites;
        if (node.parent().isPresent() && node.syncPermissions()) {
            ChannelNode parent = node.parent().orElseThrow();
            visibleOverwrite = parent.overwrite();
            effectiveRoleOverwrites = allOverwrites.getOrDefault(parent.id(), Map.of());
        }
        boolean locked = (visibleOverwrite.deny() & PermissionBit.VIEW_CHANNEL.mask()) != 0L
                || effectiveRoleOverwrites.values().stream()
                .anyMatch(overwrite -> (overwrite.deny() & PermissionBit.VIEW_CHANNEL.mask()) != 0L);
        Map<Long, PermissionOverwriteResponse> roleOverwrites = effectiveRoleOverwrites.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> new PermissionOverwriteResponse(
                                entry.getValue().allow(),
                                entry.getValue().deny()
                        )
                ));
        return new ChannelView(
                node.id(),
                node.name(),
                node.type().name(),
                node.children().stream().map(child -> toView(child, allOverwrites)).toList(),
                categoryId,
                node.syncPermissions(),
                locked,
                visibleOverwrite.allow(),
                visibleOverwrite.deny(),
                roleOverwrites
        );
    }

    public record CreateServerRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record ServerResponse(Long id, String name, Long ownerId) {
        private static ServerResponse from(Server server) {
            return new ServerResponse(server.id(), server.name(), server.ownerId());
        }
    }

    public record ServerMembershipResponse(Long id, String name, Long ownerId, boolean admin) {
    }

    public record RoleResponse(Long id, String name, long permissions, boolean isDefault) {
        private static RoleResponse from(ServerRole role) {
            return new RoleResponse(role.id(), role.name(), role.permissions(), role.isDefault());
        }
    }

    public record PermissionOverwriteResponse(long allowMask, long denyMask) {
    }

    public record ChannelView(
            Long id,
            String name,
            String type,
            List<ChannelView> children,
            Long categoryId,
            boolean syncPermissions,
            boolean locked,
            long allowMask,
            long denyMask,
            Map<Long, PermissionOverwriteResponse> roleOverwrites
    ) {
    }

    public record ServerTreeResponse(Long serverId, String name, List<ChannelView> nodes) {
    }
}
