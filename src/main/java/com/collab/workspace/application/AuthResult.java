package com.collab.workspace.application;

import com.collab.workspace.domain.user.User;

public record AuthResult(User user, String accessToken) {
}
