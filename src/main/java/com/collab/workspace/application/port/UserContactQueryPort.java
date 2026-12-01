package com.collab.workspace.application.port;

import java.util.Optional;

public interface UserContactQueryPort {
    Optional<UserContact> findContact(Long userId);

    record UserContact(String email, String displayName) {}
}
