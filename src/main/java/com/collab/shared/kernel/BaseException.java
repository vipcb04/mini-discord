package com.collab.shared.kernel;

/**
 * Base type for domain and application exceptions shared across modules.
 */
public abstract class BaseException extends RuntimeException {
    protected BaseException(String message) {
        super(message);
    }

    protected BaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
