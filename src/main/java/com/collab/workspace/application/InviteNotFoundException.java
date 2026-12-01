package com.collab.workspace.application;

import com.collab.shared.kernel.BaseException;

public final class InviteNotFoundException extends BaseException {
    public InviteNotFoundException(String code) {
        super("Invite code not found: " + code);
    }
}
