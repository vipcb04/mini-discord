package com.collab.workspace.domain.invite;

import com.collab.shared.kernel.BaseException;

public final class InviteCodeGenerationException extends BaseException {
    public InviteCodeGenerationException() {
        super("Unable to generate a unique invite code after five attempts");
    }
}
