package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionOverwrite;

public record ChannelData(
        Long id,
        Long serverId,
        Long categoryId,
        String name,
        ChannelType type,
        int position,
        boolean syncPermissions,
        int slowmodeSeconds,
        PermissionOverwrite overwrite
) {
    public ChannelData {
        overwrite = overwrite == null ? PermissionOverwrite.EMPTY : overwrite;
    }

    public ChannelData withPermissions(PermissionOverwrite newOverwrite, boolean sync) {
        return new ChannelData(
                id,
                serverId,
                categoryId,
                name,
                type,
                position,
                sync,
                slowmodeSeconds,
                newOverwrite
        );
    }
}
