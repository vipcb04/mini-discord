package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "member_roles", catalog = "workspace_iam")
public class MemberRoleJpaEntity {
    @EmbeddedId
    private MemberRoleId id;

    protected MemberRoleJpaEntity() {
    }

    public MemberRoleJpaEntity(Long serverId, Long userId, Long roleId) {
        this.id = new MemberRoleId(serverId, userId, roleId);
    }
}
