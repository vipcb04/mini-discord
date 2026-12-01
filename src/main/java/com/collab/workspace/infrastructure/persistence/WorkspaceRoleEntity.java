package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles", catalog = "workspace_iam")
public class WorkspaceRoleEntity {
    @Id
    private Long id;

    @Column(name = "server_id", nullable = false)
    private Long serverId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private long permissions;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault;

    protected WorkspaceRoleEntity() {
    }

    public WorkspaceRoleEntity(Long id, Long serverId, String name, long permissions, boolean isDefault) {
        this.id = id;
        this.serverId = serverId;
        this.name = name;
        this.permissions = permissions;
        this.isDefault = isDefault;
    }

    public Long getId() {
        return id;
    }

    public Long getServerId() {
        return serverId;
    }

    public String getName() {
        return name;
    }

    public long getPermissions() {
        return permissions;
    }

    public boolean isDefault() {
        return isDefault;
    }
}
