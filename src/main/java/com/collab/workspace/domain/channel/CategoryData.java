package com.collab.workspace.domain.channel;

import com.collab.workspace.domain.permission.PermissionOverwrite;

public record CategoryData(
        Long id,
        Long serverId,
        String name,
        int position,
        boolean syncDefault,
        PermissionOverwrite overwrite
) {
    public CategoryData {
        overwrite = overwrite == null ? PermissionOverwrite.EMPTY : overwrite;
    }
}
