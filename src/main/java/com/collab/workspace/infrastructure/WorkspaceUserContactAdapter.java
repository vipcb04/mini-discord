package com.collab.workspace.infrastructure;

import com.collab.workspace.application.port.UserContactQueryPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import org.springframework.stereotype.Component;

@Component
public class WorkspaceUserContactAdapter implements UserContactQueryPort {
    private final UserRepositoryPort users;

    public WorkspaceUserContactAdapter(UserRepositoryPort users) {
        this.users = users;
    }

    @Override
    public java.util.Optional<UserContact> findContact(Long userId) {
        return users.findById(userId)
                .map(user -> new UserContact(user.email(), user.displayName()));
    }
}
