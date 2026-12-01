package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.application.port.RoleRepositoryPort;
import com.collab.workspace.domain.server.ServerRole;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class RoleRepositoryAdapter implements RoleRepositoryPort {
    private final SpringDataRoleRepository repository;

    public RoleRepositoryAdapter(SpringDataRoleRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<ServerRole> saveAll(List<ServerRole> roles) {
        return repository.saveAll(roles.stream().map(RoleRepositoryAdapter::toEntity).toList())
                .stream()
                .map(RoleRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public Optional<ServerRole> findById(Long roleId) {
        return repository.findById(roleId).map(RoleRepositoryAdapter::toDomain);
    }

    @Override
    public List<ServerRole> findByServerId(Long serverId) {
        return repository.findAllByServerId(serverId).stream()
                .map(RoleRepositoryAdapter::toDomain)
                .toList();
    }

    private static WorkspaceRoleEntity toEntity(ServerRole role) {
        return new WorkspaceRoleEntity(
                role.id(),
                role.serverId(),
                role.name(),
                role.permissions(),
                role.isDefault()
        );
    }

    private static ServerRole toDomain(WorkspaceRoleEntity entity) {
        return new ServerRole(
                entity.getId(),
                entity.getServerId(),
                entity.getName(),
                entity.getPermissions(),
                entity.isDefault()
        );
    }
}
