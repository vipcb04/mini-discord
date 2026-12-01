package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.application.port.AuditLogRepositoryPort;
import com.collab.workspace.domain.audit.AuditEntry;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AuditLogRepositoryAdapter implements AuditLogRepositoryPort {
    private final SpringDataAuditLogRepository repository;

    public AuditLogRepositoryAdapter(SpringDataAuditLogRepository repository) {
        this.repository = repository;
    }

    @Override
    public AuditEntry save(AuditEntry entry) {
        return repository.save(new AuditLogJpaEntity(entry)).toDomain();
    }

    @Override
    public List<AuditEntry> findBeforeId(Long serverId, Long beforeId, int limit) {
        return repository.findBeforeId(serverId, beforeId, limit).stream()
                .map(AuditLogJpaEntity::toDomain)
                .toList();
    }
}
