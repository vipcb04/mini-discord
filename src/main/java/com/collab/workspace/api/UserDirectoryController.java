package com.collab.workspace.api;

import com.collab.workspace.application.ListUserDirectoryUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserDirectoryController {

    private final ListUserDirectoryUseCase listUsers;

    public UserDirectoryController(ListUserDirectoryUseCase listUsers) {
        this.listUsers = listUsers;
    }

    @GetMapping("/directory")
    public List<UserSummary> directory() {
        return listUsers.execute().stream()
                .map(u -> new UserSummary(u.id().toString(), u.displayName(), u.avatarUrl(), u.bio(), u.bannerColor()))
                .toList();
    }

    public record UserSummary(
            String userId,
            String displayName,
            String avatarUrl,
            String bio,
            String bannerColor
    ) {}
}
