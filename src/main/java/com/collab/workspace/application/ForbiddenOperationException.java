package com.collab.workspace.application;

import com.collab.shared.kernel.BaseException;

public final class ForbiddenOperationException extends BaseException {
    public ForbiddenOperationException() {
        super("Administrator permission is required for this operation");
    }
}
