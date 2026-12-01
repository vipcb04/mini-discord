package com.collab.workspace.domain.invite;

import com.collab.shared.kernel.BaseException;

/**
 * Pattern: BUILDER | Role: Product State Exception | Why: Reports attempts to consume an invite with no uses remaining.
 */
public final class InviteExhaustedException extends BaseException {
    public InviteExhaustedException(String code) {
        super("Invite code has no uses remaining: " + code);
    }
}
