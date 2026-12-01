package com.collab.workspace.domain.invite;

import com.collab.shared.kernel.BaseException;

/**
 * Pattern: BUILDER | Role: Product State Exception | Why: Reports attempts to consume an expired invite.
 */
public final class InviteExpiredException extends BaseException {
    public InviteExpiredException(String code) {
        super("Invite code has expired: " + code);
    }
}
