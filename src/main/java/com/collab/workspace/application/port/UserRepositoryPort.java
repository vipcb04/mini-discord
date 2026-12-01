package com.collab.workspace.application.port;

import com.collab.workspace.domain.user.User;

import java.util.Optional;

public interface UserRepositoryPort {
    Optional<User> findByEmail(String email);

    Optional<User> findById(Long id);

    User save(User user);

    default java.util.List<User> findAll() {
        return java.util.List.of();
    }
}
