package com.collab.workspace.application;

import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.user.User;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ListUserDirectoryUseCase {

    private final UserRepositoryPort users;

    public ListUserDirectoryUseCase(UserRepositoryPort users) {
        this.users = users;
    }

    public List<User> execute() {
        return users.findAll();
    }
}
