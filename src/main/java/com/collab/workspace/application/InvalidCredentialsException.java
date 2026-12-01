package com.collab.workspace.application;

import com.collab.shared.kernel.BaseException;

public final class InvalidCredentialsException extends BaseException {
    public InvalidCredentialsException() {
        super("Email or password is incorrect");
    }
}
