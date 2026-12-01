package com.collab.workspace.application;

import com.collab.shared.kernel.BaseException;

public final class WorkspaceResourceNotFoundException extends BaseException {
    public WorkspaceResourceNotFoundException(String resource, Long id) {
        super(resource + " not found: " + id);
    }
}
