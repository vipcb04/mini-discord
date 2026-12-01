package com.collab.workspace.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataServerMemberRepository extends JpaRepository<ServerMemberJpaEntity, ServerMemberId> {
    List<ServerMemberJpaEntity> findAllByIdUserId(Long userId);
    List<ServerMemberJpaEntity> findAllByIdServerId(Long serverId);
}
