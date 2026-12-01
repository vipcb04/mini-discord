package com.collab.workspace.application;

import com.collab.workspace.application.port.PasswordHasherPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.user.User;

import java.util.Objects;

public final class ChangePasswordUseCase {
    private final UserRepositoryPort users;
    private final PasswordHasherPort passwordHasher;

    public ChangePasswordUseCase(UserRepositoryPort users, PasswordHasherPort passwordHasher) {
        this.users = Objects.requireNonNull(users);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
    }

    public void execute(Long userId, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 8 ký tự.");
        }
        User user = users.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (currentPassword == null || !passwordHasher.matches(currentPassword, user.passwordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác.");
        }
        String newHash = passwordHasher.hash(newPassword);
        users.save(user.withPasswordHash(newHash));
    }
}
