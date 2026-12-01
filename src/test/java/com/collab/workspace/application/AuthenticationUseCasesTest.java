package com.collab.workspace.application;

import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.port.PasswordHasherPort;
import com.collab.workspace.application.port.TokenIssuerPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthenticationUseCasesTest {
    private final FakeUsers users = new FakeUsers();
    private final FakePasswordHasher passwords = new FakePasswordHasher();
    private final FakeTokenIssuer tokens = new FakeTokenIssuer();

    @Test
    @DisplayName("Đăng ký lưu user đã hash mật khẩu và trả access token")
    void registerSavesHashedUserAndIssuesToken() {
        RegisterUseCase useCase = new RegisterUseCase(
                users,
                passwords,
                tokens,
                new SnowflakeIdGenerator(1)
        );

        AuthResult result = useCase.execute("  USER@example.com ", "password", "User", null);

        assertThat(result.user().email()).isEqualTo("user@example.com");
        assertThat(result.user().passwordHash()).isEqualTo("hashed:password");
        assertThat(result.accessToken()).isEqualTo("token:" + result.user().id());
    }

    @Test
    @DisplayName("Đăng ký từ chối email đã tồn tại")
    void registerRejectsDuplicateEmail() {
        users.save(new User(1L, "user@example.com", "hashed", "User", null));
        RegisterUseCase useCase = new RegisterUseCase(
                users,
                passwords,
                tokens,
                new SnowflakeIdGenerator(1)
        );

        assertThatThrownBy(() -> useCase.execute("USER@example.com", "password", "User", null))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    @Test
    @DisplayName("Đăng nhập từ chối mật khẩu sai mà không phát hành token")
    void loginRejectsIncorrectPassword() {
        users.save(new User(1L, "user@example.com", "hashed:correct", "User", null));
        LoginUseCase useCase = new LoginUseCase(users, passwords, tokens);

        assertThatThrownBy(() -> useCase.execute("user@example.com", "wrong"))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(tokens.issuedUserIds).isEmpty();
    }

    @Test
    @DisplayName("Profile use case đọc và cập nhật profile qua repository port")
    void profileUseCasesReadAndUpdateUser() {
        users.save(new User(42L, "user@example.com", "hashed", "Old", null));
        GetProfileUseCase getProfile = new GetProfileUseCase(users);
        UpdateProfileUseCase updateProfile = new UpdateProfileUseCase(users);

        User updated = updateProfile.execute(42L, "New", "https://example.com/avatar.png");

        assertThat(getProfile.execute(42L)).isEqualTo(updated);
        assertThat(updated.displayName()).isEqualTo("New");
        assertThat(updated.avatarUrl()).isEqualTo("https://example.com/avatar.png");
    }

    private static final class FakeUsers implements UserRepositoryPort {
        private final Map<Long, User> byId = new HashMap<>();
        private final Map<String, Long> idsByEmail = new HashMap<>();

        @Override
        public Optional<User> findByEmail(String email) {
            Long id = idsByEmail.get(email);
            return id == null ? Optional.empty() : findById(id);
        }

        @Override
        public Optional<User> findById(Long id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public User save(User user) {
            byId.put(user.id(), user);
            idsByEmail.put(user.email(), user.id());
            return user;
        }
    }

    private static final class FakePasswordHasher implements PasswordHasherPort {
        @Override
        public String hash(String rawPassword) {
            return "hashed:" + rawPassword;
        }

        @Override
        public boolean matches(String rawPassword, String passwordHash) {
            return hash(rawPassword).equals(passwordHash);
        }
    }

    private static final class FakeTokenIssuer implements TokenIssuerPort {
        private final Map<String, Long> issuedUserIds = new HashMap<>();

        @Override
        public String issue(Long userId) {
            issuedUserIds.put("token:" + userId, userId);
            return "token:" + userId;
        }

        @Override
        public Long verifyAndGetUserId(String token) {
            return issuedUserIds.get(token);
        }
    }
}
