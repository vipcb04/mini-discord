package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * [MEMBER 1 - DATABASE EXAMPLE]
 * Notice `catalog = "workspace_iam"` -> maps directly to MySQL database `workspace_iam`.
 */
@Entity
@Table(name = "servers", catalog = "workspace_iam")
public class WorkspaceServerEntity {

    @Id
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false)
    private Instant createdAt;

    protected WorkspaceServerEntity() {
    }

    public WorkspaceServerEntity(Long id, String name, Long ownerId, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.ownerId = ownerId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
