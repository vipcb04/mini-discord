package com.collab.workspace.application.port;

public interface TokenIssuerPort {
    String issue(Long userId);

    Long verifyAndGetUserId(String token);
}
