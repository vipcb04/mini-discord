package com.collab.workspace.application;

import com.collab.shared.kernel.BaseException;

public final class InvalidTokenException extends BaseException {
    public InvalidTokenException() {
        super("Access token is invalid or expired");
    }
}
