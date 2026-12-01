package com.collab.workspace.application;

import com.collab.workspace.application.port.PasswordHasherPort;
import com.collab.workspace.application.port.TokenIssuerPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.user.User;

import java.util.Objects;

public final class LoginUseCase {
    private final UserRepositoryPort users;
    private final PasswordHasherPort passwordHasher;
    private final TokenIssuerPort tokenIssuer;

    public LoginUseCase(
            UserRepositoryPort users,
            PasswordHasherPort passwordHasher,
            TokenIssuerPort tokenIssuer
    ) {
        this.users = Objects.requireNonNull(users);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.tokenIssuer = Objects.requireNonNull(tokenIssuer);
    }

    public AuthResult execute(String email, String rawPassword) {
        User user = users.findByEmail(RegisterUseCase.normalizeEmail(email))
                .filter(account -> passwordHasher.matches(rawPassword, account.passwordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return new AuthResult(user, tokenIssuer.issue(user.id()));
    }
}
