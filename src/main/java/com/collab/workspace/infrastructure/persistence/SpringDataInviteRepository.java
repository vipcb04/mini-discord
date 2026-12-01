package com.collab.workspace.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataInviteRepository extends JpaRepository<InviteCodeEntity, String> {
    List<InviteCodeEntity> findAllByServerIdOrderByCodeAsc(Long serverId);
}
