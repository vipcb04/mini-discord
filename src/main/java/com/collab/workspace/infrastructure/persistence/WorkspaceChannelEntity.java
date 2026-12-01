package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "channels", catalog = "workspace_iam")
public class WorkspaceChannelEntity {
    @Id
    private Long id;

    @Column(name = "server_id", nullable = false)
    private Long serverId;

    @Column(name = "category_id")
    private Long categoryId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 32)
    private String type;

    @Column(nullable = false)
    private int position;

    @Column(name = "sync_permissions", nullable = false)
    private boolean syncPermissions;

    @Column(name = "slowmode_seconds", nullable = false)
    private int slowmodeSeconds;

    @Column(name = "allow_mask", nullable = false)
    private long allowMask;

    @Column(name = "deny_mask", nullable = false)
    private long denyMask;

    protected WorkspaceChannelEntity() {
    }

    public WorkspaceChannelEntity(
            Long id,
            Long serverId,
            Long categoryId,
            String name,
            String type,
            int position,
            boolean syncPermissions,
            int slowmodeSeconds,
            long allowMask,
            long denyMask
    ) {
        this.id = id;
        this.serverId = serverId;
        this.categoryId = categoryId;
        this.name = name;
        this.type = type;
        this.position = position;
        this.syncPermissions = syncPermissions;
        this.slowmodeSeconds = slowmodeSeconds;
        this.allowMask = allowMask;
        this.denyMask = denyMask;
    }

    public Long getId() {
        return id;
    }

    public Long getServerId() {
        return serverId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public int getPosition() {
        return position;
    }

    public boolean isSyncPermissions() {
        return syncPermissions;
    }

    public int getSlowmodeSeconds() {
        return slowmodeSeconds;
    }

    public long getAllowMask() {
        return allowMask;
    }

    public long getDenyMask() {
        return denyMask;
    }
}
