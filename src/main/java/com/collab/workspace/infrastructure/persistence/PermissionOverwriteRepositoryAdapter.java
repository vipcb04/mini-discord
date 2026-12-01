package com.collab.workspace.infrastructure.persistence;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.RolePermissionOverwriteRepositoryPort;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import com.collab.workspace.domain.permission.PermissionOverwriteTarget;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Repository
public class PermissionOverwriteRepositoryAdapter implements RolePermissionOverwriteRepositoryPort {
    private final SpringDataPermissionOverwriteRepository repository;
    private final SnowflakeIdGenerator ids;

    public PermissionOverwriteRepositoryAdapter(
            SpringDataPermissionOverwriteRepository repository,
            SnowflakeIdGenerator ids
    ) {
        this.repository = Objects.requireNonNull(repository);
        this.ids = Objects.requireNonNull(ids);
    }

    @Override
    public Map<Long, PermissionOverwrite> findByTarget(PermissionOverwriteTarget target, Long targetId) {
        return repository.findAllByTargetTypeAndTargetId(target, targetId).stream()
                .collect(Collectors.toUnmodifiableMap(
                        WorkspacePermissionOverwriteEntity::getRoleId,
                        row -> new PermissionOverwrite(row.getAllowMask(), row.getDenyMask())
                ));
    }

    @Override
    public void replaceByTarget(
            PermissionOverwriteTarget target,
            Long targetId,
            Map<Long, PermissionOverwrite> overwrites
    ) {
        repository.deleteAllByTargetTypeAndTargetId(target, targetId);
        repository.saveAll(overwrites.entrySet().stream()
                .map(entry -> new WorkspacePermissionOverwriteEntity(
                        ids.nextId(),
                        target,
                        targetId,
                        entry.getKey(),
                        entry.getValue().allow(),
                        entry.getValue().deny()
                ))
                .toList());
    }
}
