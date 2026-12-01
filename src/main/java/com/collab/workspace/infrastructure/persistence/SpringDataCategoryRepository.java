package com.collab.workspace.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataCategoryRepository extends JpaRepository<WorkspaceCategoryEntity, Long> {
    List<WorkspaceCategoryEntity> findAllByServerIdOrderByPositionAsc(Long serverId);
}
