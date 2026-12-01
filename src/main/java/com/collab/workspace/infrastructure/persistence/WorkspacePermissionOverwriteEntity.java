package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.domain.permission.PermissionOverwriteTarget;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "permission_overwrites", catalog = "workspace_iam")
public class WorkspacePermissionOverwriteEntity {
    @Id
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 16)
    private PermissionOverwriteTarget targetType;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "allow_mask", nullable = false)
    private long allowMask;

    @Column(name = "deny_mask", nullable = false)
    private long denyMask;

    protected WorkspacePermissionOverwriteEntity() {
    }

    public WorkspacePermissionOverwriteEntity(
            Long id,
            PermissionOverwriteTarget targetType,
            Long targetId,
            Long roleId,
            long allowMask,
            long denyMask
    ) {
        this.id = id;
        this.targetType = targetType;
        this.targetId = targetId;
        this.roleId = roleId;
        this.allowMask = allowMask;
        this.denyMask = denyMask;
    }

    public Long getId() {
        return id;
    }

    public PermissionOverwriteTarget getTargetType() {
        return targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public long getAllowMask() {
        return allowMask;
    }

    public long getDenyMask() {
        return denyMask;
    }
}
