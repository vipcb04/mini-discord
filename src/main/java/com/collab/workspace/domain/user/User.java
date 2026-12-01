package com.collab.workspace.domain.user;

import java.util.Objects;

/**
 * Framework-free workspace user identity and profile.
 */
public record User(
        Long id,
        String email,
        String passwordHash,
        String displayName,
        String avatarUrl,
        String bio,
        String bannerColor
) {
    public User {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(passwordHash, "passwordHash must not be null");
        Objects.requireNonNull(displayName, "displayName must not be null");
    }

    public User(Long id, String email, String passwordHash, String displayName, String avatarUrl) {
        this(id, email, passwordHash, displayName, avatarUrl, null, null);
    }

    public User withProfile(String displayName, String avatarUrl) {
        return new User(id, email, passwordHash, displayName, avatarUrl, bio, bannerColor);
    }

    public User withProfile(String displayName, String avatarUrl, String bio, String bannerColor) {
        return new User(id, email, passwordHash, displayName, avatarUrl, bio, bannerColor);
    }

    public User withPasswordHash(String newPasswordHash) {
        return new User(id, email, newPasswordHash, displayName, avatarUrl, bio, bannerColor);
    }
}
