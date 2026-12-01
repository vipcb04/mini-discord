package com.collab.workspace.api;

import com.collab.workspace.application.ChangePasswordUseCase;
import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.application.GetProfileUseCase;
import com.collab.workspace.application.UpdateProfileUseCase;
import com.collab.workspace.domain.user.User;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me")
public class UserController {
    private final GetProfileUseCase getProfileUseCase;
    private final UpdateProfileUseCase updateProfileUseCase;

    @Autowired(required = false)
    private ChangePasswordUseCase changePasswordUseCase;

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
        User user = (request.bio() == null && request.bannerColor() == null)
                ? updateProfileUseCase.execute(currentUser.userId(), request.displayName(), request.avatarUrl())
                : updateProfileUseCase.execute(
                        currentUser.userId(),
                        request.displayName(),
                        request.avatarUrl(),
                        request.bio(),
                        request.bannerColor()
                );
        return ProfileResponse.from(user);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        if (changePasswordUseCase == null) {
            throw new IllegalStateException("ChangePasswordUseCase not configured.");
        }
        changePasswordUseCase.execute(
                currentUser.userId(),
                request.currentPassword(),
                request.newPassword()
        );
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String displayName,
            @Size(max = 2048) String avatarUrl,
            @Size(max = 300) String bio,
            @Size(max = 20) String bannerColor
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {
    }

    public record ProfileResponse(
            Long userId,
            String email,
            String displayName,
            String avatarUrl,
            String bio,
            String bannerColor
    ) {
        private static ProfileResponse from(User user) {
            return new ProfileResponse(
                    user.id(),
                    user.email(),
                    user.displayName(),
                    user.avatarUrl(),
                    user.bio(),
                    user.bannerColor()
            );
        }
    }
}
