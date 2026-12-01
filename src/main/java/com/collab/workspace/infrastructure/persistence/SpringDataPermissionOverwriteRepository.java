package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.domain.permission.PermissionOverwriteTarget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataPermissionOverwriteRepository
        extends JpaRepository<WorkspacePermissionOverwriteEntity, Long> {
    List<WorkspacePermissionOverwriteEntity> findAllByTargetTypeAndTargetId(
            PermissionOverwriteTarget targetType,
            Long targetId
    );

    void deleteAllByTargetTypeAndTargetId(PermissionOverwriteTarget targetType, Long targetId);
}
