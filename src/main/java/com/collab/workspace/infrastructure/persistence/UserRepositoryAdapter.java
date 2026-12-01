package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.application.EmailAlreadyRegisteredException;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.user.User;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public class UserRepositoryAdapter implements UserRepositoryPort {
    private final SpringDataUserRepository repository;

    public UserRepositoryAdapter(SpringDataUserRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return repository.findByEmail(email).map(UserRepositoryAdapter::toDomain);
    }

    @Override
    public Optional<User> findById(Long id) {
        return repository.findById(id).map(UserRepositoryAdapter::toDomain);
    }

    @Override
    public java.util.List<User> findAll() {
        return repository.findAll().stream().map(UserRepositoryAdapter::toDomain).toList();
    }

    @Override
    public User save(User user) {
        Instant createdAt = repository.findById(user.id())
                .map(UserJpaEntity::getCreatedAt)
                .orElseGet(Instant::now);
        UserJpaEntity entity = new UserJpaEntity(
                user.id(),
                user.email(),
                user.passwordHash(),
                user.displayName(),
                user.avatarUrl(),
                user.bio(),
                user.bannerColor(),
                createdAt
        );
        try {
            return toDomain(repository.save(entity));
        } catch (DataIntegrityViolationException exception) {
            if (repository.findByEmail(user.email()).isPresent()) {
                throw new EmailAlreadyRegisteredException();
            }
            throw exception;
        }
    }

    private static User toDomain(UserJpaEntity entity) {
        return new User(
                entity.getId(),
                entity.getEmail(),
                entity.getPasswordHash(),
                entity.getDisplayName(),
                entity.getAvatarUrl(),
                entity.getBio(),
                entity.getBannerColor()
        );
    }
}
