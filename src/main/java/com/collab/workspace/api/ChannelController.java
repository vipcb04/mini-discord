package com.collab.workspace.api;

import com.collab.workspace.application.CreateChannelUseCase;
import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.application.UpdateChannelPermissionUseCase;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class ChannelController {
    private final CreateChannelUseCase createChannel;
    private final UpdateChannelPermissionUseCase updatePermissions;

    public ChannelController(
            CreateChannelUseCase createChannel,
            UpdateChannelPermissionUseCase updatePermissions
    ) {
        this.createChannel = createChannel;
        this.updatePermissions = updatePermissions;
    }

    @PostMapping("/api/servers/{serverId}/channels")
    public ChannelResponse create(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId,
            @Valid @RequestBody CreateChannelRequest request
    ) {
        ChannelData channel = createChannel.execute(
                currentUser.userId(),
                serverId,
                request.categoryId(),
                request.name(),
                request.type(),
                request.position(),
                request.slowmodeSeconds()
        );
        return ChannelResponse.from(channel);
    }

    @PutMapping("/api/channels/{channelId}/permissions")
    public ChannelResponse updatePermissions(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long channelId,
            @Valid @RequestBody UpdatePermissionsRequest request
    ) {
        ChannelData channel = updatePermissions.execute(
                currentUser.userId(),
                channelId,
                new PermissionOverwrite(request.allowMask(), request.denyMask()),
                request.syncPermissions(),
                toRoleOverwrites(request.roleOverwrites())
        );
        return ChannelResponse.from(channel);
    }

    private static Map<Long, PermissionOverwrite> toRoleOverwrites(List<RoleOverwriteRequest> requested) {
        Map<Long, PermissionOverwrite> overwrites = new LinkedHashMap<>();
        if (requested == null) {
            return Map.of();
        }
        for (RoleOverwriteRequest entry : requested) {
            if (overwrites.putIfAbsent(
                    entry.roleId(),
                    new PermissionOverwrite(entry.allowMask(), entry.denyMask())
            ) != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate roleId in roleOverwrites");
            }
        }
        return Map.copyOf(overwrites);
    }

    public record CreateChannelRequest(
            Long categoryId,
            @NotBlank @Size(max = 100) String name,
            @NotNull ChannelType type,
            @Min(0) int position,
            @Min(0) int slowmodeSeconds
    ) {
    }

    public record UpdatePermissionsRequest(
            @NotNull Long allowMask,
            @NotNull Long denyMask,
            @NotNull Boolean syncPermissions,
            List<@Valid RoleOverwriteRequest> roleOverwrites
    ) {
    }

    public record RoleOverwriteRequest(
            @NotNull Long roleId,
            @NotNull Long allowMask,
            @NotNull Long denyMask
    ) {
    }

    public record ChannelResponse(
            Long id,
            Long serverId,
            Long categoryId,
            String name,
            ChannelType type,
            int position,
            boolean syncPermissions,
            int slowmodeSeconds,
            long allowMask,
            long denyMask
    ) {
        private static ChannelResponse from(ChannelData channel) {
            return new ChannelResponse(
                    channel.id(),
                    channel.serverId(),
                    channel.categoryId(),
                    channel.name(),
                    channel.type(),
                    channel.position(),
                    channel.syncPermissions(),
                    channel.slowmodeSeconds(),
                    channel.overwrite().allow(),
                    channel.overwrite().deny()
            );
        }
    }
}
