package com.collab.workspace.application;

import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.user.User;

import java.util.Objects;

public final class UpdateProfileUseCase {
    private final UserRepositoryPort users;

    public UpdateProfileUseCase(UserRepositoryPort users) {
        this.users = Objects.requireNonNull(users);
    }

    public User execute(Long userId, String displayName, String avatarUrl) {
        User user = users.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        return users.save(user.withProfile(displayName, avatarUrl));
    }
}
