package com.collab.workspace.application;

import com.collab.shared.kernel.BaseException;

public final class AlreadyServerMemberException extends BaseException {
    public AlreadyServerMemberException() {
        super("User is already a member of this server");
    }
}
