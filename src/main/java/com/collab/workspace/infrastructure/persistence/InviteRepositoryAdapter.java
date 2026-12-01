package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.application.port.InviteRepositoryPort;
import com.collab.workspace.domain.invite.InviteCode;
import com.collab.workspace.domain.invite.InviteCodeGenerationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class InviteRepositoryAdapter implements InviteRepositoryPort {
    private final SpringDataInviteRepository repository;

    public InviteRepositoryAdapter(SpringDataInviteRepository repository) {
        this.repository = repository;
    }

    @Override
    public InviteCode save(InviteCode invite) {
        Optional<InviteCodeEntity> current = repository.findById(invite.code());
        if (current.isPresent()) {
            InviteCodeEntity entity = current.get();
            if (!Objects.equals(entity.getVersion(), invite.version())) {
                throw new ObjectOptimisticLockingFailureException(InviteCodeEntity.class, invite.code());
            }
            entity.setUsedCount(invite.usedCount());
            return toDomain(repository.save(entity));
        }

        try {
            return toDomain(repository.save(new InviteCodeEntity(
                    invite.code(),
                    invite.serverId(),
                    invite.createdBy(),
                    invite.expiresAt(),
                    invite.maxUses(),
                    invite.usedCount()
            )));
        } catch (DataIntegrityViolationException exception) {
            if (repository.existsById(invite.code())) {
                throw new InviteCodeGenerationException();
            }
            throw exception;
        }
    }

    @Override
    public Optional<InviteCode> findByCode(String code) {
        return repository.findById(code).map(InviteRepositoryAdapter::toDomain);
    }

    @Override
    public boolean existsByCode(String code) {
        return repository.existsById(code);
    }

    @Override
    public List<InviteCode> findByServerId(Long serverId) {
        return repository.findAllByServerIdOrderByCodeAsc(serverId).stream()
                .map(InviteRepositoryAdapter::toDomain)
                .toList();
    }

    private static InviteCode toDomain(InviteCodeEntity entity) {
        return new InviteCode(
                entity.getCode(),
                entity.getServerId(),
                entity.getCreatedBy(),
                entity.getExpiresAt(),
                entity.getMaxUses(),
                entity.getUsedCount(),
                entity.getVersion() == null ? 0L : entity.getVersion()
        );
    }
}
