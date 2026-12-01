package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categories", catalog = "workspace_iam")
public class WorkspaceCategoryEntity {
    @Id
    private Long id;

    @Column(name = "server_id", nullable = false)
    private Long serverId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int position;

    @Column(name = "sync_default", nullable = false)
    private boolean syncDefault;

    @Column(name = "allow_mask", nullable = false)
    private long allowMask;

    @Column(name = "deny_mask", nullable = false)
    private long denyMask;

    protected WorkspaceCategoryEntity() {
    }

    public WorkspaceCategoryEntity(
            Long id,
            Long serverId,
            String name,
            int position,
            boolean syncDefault,
            long allowMask,
            long denyMask
    ) {
        this.id = id;
        this.serverId = serverId;
        this.name = name;
        this.position = position;
        this.syncDefault = syncDefault;
        this.allowMask = allowMask;
        this.denyMask = denyMask;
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

    public int getPosition() {
        return position;
    }

    public boolean isSyncDefault() {
        return syncDefault;
    }

    public long getAllowMask() {
        return allowMask;
    }

    public long getDenyMask() {
        return denyMask;
    }
}
