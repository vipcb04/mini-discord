package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "invites", catalog = "workspace_iam")
public class InviteCodeEntity {
    @Id
    @Column(length = 6, columnDefinition = "CHAR(6)")
    private String code;

    @Column(name = "server_id", nullable = false)
    private Long serverId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "max_uses")
    private Integer maxUses;

    @Column(name = "used_count", nullable = false)
    private int usedCount;

    @Version
    @Column(nullable = false)
    private Long version;

    protected InviteCodeEntity() {
    }

    public InviteCodeEntity(
            String code,
            Long serverId,
            Long createdBy,
            Instant expiresAt,
            Integer maxUses,
            int usedCount
    ) {
        this.code = code;
        this.serverId = serverId;
        this.createdBy = createdBy;
        this.expiresAt = expiresAt;
        this.maxUses = maxUses;
        this.usedCount = usedCount;
    }

    public String getCode() {
        return code;
    }

    public Long getServerId() {
        return serverId;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Integer getMaxUses() {
        return maxUses;
    }

    public int getUsedCount() {
        return usedCount;
    }

    public Long getVersion() {
        return version;
    }

    public void setUsedCount(int usedCount) {
        this.usedCount = usedCount;
    }
}
