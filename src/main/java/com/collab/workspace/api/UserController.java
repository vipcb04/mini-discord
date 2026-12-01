package com.collab.workspace.api;

import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.application.GetProfileUseCase;
import com.collab.workspace.application.UpdateProfileUseCase;
import com.collab.workspace.domain.user.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
public class UserController {
    private final GetProfileUseCase getProfileUseCase;
    private final UpdateProfileUseCase updateProfileUseCase;

    public UserController(
            GetProfileUseCase getProfileUseCase,
            UpdateProfileUseCase updateProfileUseCase
    ) {
        this.getProfileUseCase = getProfileUseCase;
        this.updateProfileUseCase = updateProfileUseCase;
    }

    @GetMapping
    public ProfileResponse getProfile(@AuthenticationPrincipal CurrentUser currentUser) {
        return ProfileResponse.from(getProfileUseCase.execute(currentUser.userId()));
    }

    @PutMapping
    public ProfileResponse updateProfile(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        User user = updateProfileUseCase.execute(
                currentUser.userId(),
                request.displayName(),
                request.avatarUrl()
        );
        return ProfileResponse.from(user);
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String displayName,
            @Size(max = 2048) String avatarUrl
    ) {
    }

    public record ProfileResponse(Long userId, String email, String displayName, String avatarUrl) {
        private static ProfileResponse from(User user) {
            return new ProfileResponse(user.id(), user.email(), user.displayName(), user.avatarUrl());
        }
    }
}
