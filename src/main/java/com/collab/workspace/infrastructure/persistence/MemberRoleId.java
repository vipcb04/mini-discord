package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class MemberRoleId implements Serializable {
    @Column(name = "server_id")
    private Long serverId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "role_id")
    private Long roleId;

    protected MemberRoleId() {
    }

    public MemberRoleId(Long serverId, Long userId, Long roleId) {
        this.serverId = serverId;
        this.userId = userId;
        this.roleId = roleId;
    }

    public Long getServerId() {
        return serverId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getRoleId() {
        return roleId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MemberRoleId that)) {
            return false;
        }
        return Objects.equals(serverId, that.serverId)
                && Objects.equals(userId, that.userId)
                && Objects.equals(roleId, that.roleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(serverId, userId, roleId);
    }
}
