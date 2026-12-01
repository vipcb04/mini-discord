package com.collab.workspace.domain.invite;

import com.collab.shared.kernel.BaseException;

/**
 * Pattern: BUILDER | Role: Validation Exception | Why: Reports invalid invite construction parameters.
 */
public final class InvalidInviteException extends BaseException {
    public InvalidInviteException(String message) {
        super(message);
    }
}
