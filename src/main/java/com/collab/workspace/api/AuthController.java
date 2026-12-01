package com.collab.workspace.api;

import com.collab.workspace.application.AuthResult;
import com.collab.workspace.application.LoginUseCase;
import com.collab.workspace.application.RegisterUseCase;
import com.collab.workspace.domain.user.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final RegisterUseCase registerUseCase;
    private final LoginUseCase loginUseCase;

    public AuthController(RegisterUseCase registerUseCase, LoginUseCase loginUseCase) {
        this.registerUseCase = registerUseCase;
        this.loginUseCase = loginUseCase;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResult result = registerUseCase.execute(
                request.email(),
                request.password(),
                request.displayName(),
                request.avatarUrl()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthResponse.from(result.user(), result.accessToken()));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        AuthResult result = loginUseCase.execute(request.email(), request.password());
        return AuthResponse.from(result.user(), result.accessToken());
    }

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 100) String displayName,
            @Size(max = 2048) String avatarUrl
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(min = 1, max = 72) String password
    ) {
    }

    public record AuthResponse(
            String accessToken,
            Long userId,
            String email,
            String displayName,
            String avatarUrl
    ) {
        private static AuthResponse from(User user, String token) {
            return new AuthResponse(token, user.id(), user.email(), user.displayName(), user.avatarUrl());
        }
    }
}
