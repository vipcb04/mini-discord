package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.application.port.WorkspaceTransactionPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Objects;
import java.util.function.Supplier;

@Component
public class WorkspaceTransactionAdapter implements WorkspaceTransactionPort {
    private final TransactionTemplate transactionTemplate;

    public WorkspaceTransactionAdapter(PlatformTransactionManager transactionManager) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public <T> T execute(Supplier<T> work) {
        Objects.requireNonNull(work, "work must not be null");
        return transactionTemplate.execute(status -> work.get());
    }
}
