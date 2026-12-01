package com.collab.workspace.application.port;

import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.permission.PermissionOverwriteTarget;

import java.util.Map;

public interface RolePermissionOverwriteRepositoryPort {
    Map<Long, PermissionOverwrite> findByTarget(PermissionOverwriteTarget target, Long targetId);

    void replaceByTarget(
            PermissionOverwriteTarget target,
            Long targetId,
            Map<Long, PermissionOverwrite> overwrites
    );
}
