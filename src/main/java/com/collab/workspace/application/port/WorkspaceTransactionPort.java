package com.collab.workspace.application.port;

import java.util.function.Supplier;

public interface WorkspaceTransactionPort {
    <T> T execute(Supplier<T> work);
}
