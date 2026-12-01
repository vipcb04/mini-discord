package com.collab.workspace.application;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.PasswordHasherPort;
import com.collab.workspace.application.port.TokenIssuerPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.user.User;

import java.util.Locale;
import java.util.Objects;

public final class RegisterUseCase {
    private final UserRepositoryPort users;
    private final PasswordHasherPort passwordHasher;
    private final TokenIssuerPort tokenIssuer;
    private final SnowflakeIdGenerator idGenerator;

    public RegisterUseCase(
            UserRepositoryPort users,
            PasswordHasherPort passwordHasher,
            TokenIssuerPort tokenIssuer,
            SnowflakeIdGenerator idGenerator
    ) {
        this.users = Objects.requireNonNull(users);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.tokenIssuer = Objects.requireNonNull(tokenIssuer);
        this.idGenerator = Objects.requireNonNull(idGenerator);
    }

    public AuthResult execute(String email, String rawPassword, String displayName, String avatarUrl) {
        String normalizedEmail = normalizeEmail(email);
        if (users.findByEmail(normalizedEmail).isPresent()) {
            throw new EmailAlreadyRegisteredException();
        }

        User user = users.save(new User(
                idGenerator.nextId(),
                normalizedEmail,
                passwordHasher.hash(rawPassword),
                displayName,
                avatarUrl
        ));
        return new AuthResult(user, tokenIssuer.issue(user.id()));
    }

    static String normalizeEmail(String email) {
        return Objects.requireNonNull(email, "email must not be null")
                .trim()
                .toLowerCase(Locale.ROOT);
    }
}
