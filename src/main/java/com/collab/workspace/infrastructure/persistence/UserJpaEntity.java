package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "users", catalog = "workspace_iam")
public class UserJpaEntity {
    @Id
    private Long id;

    @Column(nullable = false, unique = true, length = 320)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(name = "avatar_url", length = 2048)
    private String avatarUrl;

    @Column(name = "bio", length = 300)
    private String bio;

    @Column(name = "banner_color", length = 20)
    private String bannerColor;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UserJpaEntity() {
    }

    public UserJpaEntity(
            Long id,
            String email,
            String passwordHash,
            String displayName,
            String avatarUrl,
            Instant createdAt
    ) {
        this(id, email, passwordHash, displayName, avatarUrl, null, null, createdAt);
    }

    public UserJpaEntity(
            Long id,
            String email,
            String passwordHash,
            String displayName,
            String avatarUrl,
            String bio,
            String bannerColor,
            Instant createdAt
    ) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.avatarUrl = avatarUrl;
        this.bio = bio;
        this.bannerColor = bannerColor;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public String getBio() {
        return bio;
    }

    public String getBannerColor() {
        return bannerColor;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
