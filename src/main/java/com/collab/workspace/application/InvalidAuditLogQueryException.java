package com.collab.workspace.application;

import com.collab.shared.kernel.BaseException;

public final class InvalidAuditLogQueryException extends BaseException {
    public InvalidAuditLogQueryException() {
        super("Audit log limit must be between 1 and 100 and cursor must be positive");
    }
}
