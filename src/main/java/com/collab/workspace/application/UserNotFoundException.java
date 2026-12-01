package com.collab.workspace.application;

import com.collab.shared.kernel.BaseException;

public final class UserNotFoundException extends BaseException {
    public UserNotFoundException(Long userId) {
        super("User not found: " + userId);
    }
}
