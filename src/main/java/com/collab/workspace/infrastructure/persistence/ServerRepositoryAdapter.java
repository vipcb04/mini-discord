package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.domain.server.Server;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public class ServerRepositoryAdapter implements ServerRepositoryPort {
    private final SpringDataServerRepository repository;
    private final SpringDataServerMemberRepository members;

    public ServerRepositoryAdapter(
            SpringDataServerRepository repository,
            SpringDataServerMemberRepository members
    ) {
        this.repository = repository;
        this.members = members;
    }

    @Override
    public Server save(Server server) {
        WorkspaceServerEntity saved = repository.save(new WorkspaceServerEntity(
                server.id(),
                server.name(),
                server.ownerId(),
                server.createdAt()
        ));
        return toDomain(saved);
    }

    @Override
    public Optional<Server> findById(Long serverId) {
        return repository.findById(serverId).map(ServerRepositoryAdapter::toDomain);
    }

    @Override
    public Optional<Server> findByOwnerIdAndName(Long ownerId, String name) {
        return repository.findFirstByOwnerIdAndNameOrderByIdAsc(ownerId, name)
                .map(ServerRepositoryAdapter::toDomain);
    }

    @Override
    public List<Server> findByMemberId(Long userId) {
        List<Long> serverIds = members.findAllByIdUserId(userId).stream()
                .map(member -> member.getId().getServerId())
                .toList();
        return repository.findAllById(serverIds).stream()
                .sorted(java.util.Comparator.comparing(WorkspaceServerEntity::getId))
                .map(ServerRepositoryAdapter::toDomain)
                .toList();
    }

    private static Server toDomain(WorkspaceServerEntity entity) {
        return new Server(entity.getId(), entity.getName(), entity.getOwnerId(), entity.getCreatedAt());
    }
}
