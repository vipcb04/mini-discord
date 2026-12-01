package com.collab.workspace.application;

import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.user.User;

import java.util.Objects;

public final class GetProfileUseCase {
    private final UserRepositoryPort users;

    public GetProfileUseCase(UserRepositoryPort users) {
        this.users = Objects.requireNonNull(users);
    }

    public User execute(Long userId) {
        return users.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    }
}
