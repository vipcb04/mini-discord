package com.collab.messaging.domain;

import com.collab.shared.kernel.BaseException;

public class MessagingDomainException extends BaseException {
    private final String code;

    public MessagingDomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
