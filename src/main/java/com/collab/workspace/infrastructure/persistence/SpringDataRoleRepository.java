package com.collab.workspace.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataRoleRepository extends JpaRepository<WorkspaceRoleEntity, Long> {
    List<WorkspaceRoleEntity> findAllByServerId(Long serverId);
}
