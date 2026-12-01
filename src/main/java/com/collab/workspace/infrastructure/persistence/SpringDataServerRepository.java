package com.collab.workspace.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataServerRepository extends JpaRepository<WorkspaceServerEntity, Long> {
    Optional<WorkspaceServerEntity> findFirstByOwnerIdAndNameOrderByIdAsc(Long ownerId, String name);
}
