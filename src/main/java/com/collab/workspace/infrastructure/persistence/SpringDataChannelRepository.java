package com.collab.workspace.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataChannelRepository extends JpaRepository<WorkspaceChannelEntity, Long> {
    List<WorkspaceChannelEntity> findAllByServerIdOrderByPositionAsc(Long serverId);
}
