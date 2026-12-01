package com.collab.workspace.application;

import com.collab.shared.kernel.BaseException;

public final class EmailAlreadyRegisteredException extends BaseException {
    public EmailAlreadyRegisteredException() {
        super("An account with this email already exists");
    }
}
