package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "server_members", catalog = "workspace_iam")
public class ServerMemberJpaEntity {
    @EmbeddedId
    private ServerMemberId id;

    @Column(name = "joined_at", nullable = false)
    private Instant joinedAt;

    protected ServerMemberJpaEntity() {
    }

    public ServerMemberJpaEntity(Long serverId, Long userId, Instant joinedAt) {
        this.id = new ServerMemberId(serverId, userId);
        this.joinedAt = joinedAt;
    }

    public ServerMemberId getId() {
        return id;
    }
}
