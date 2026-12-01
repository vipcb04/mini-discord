package com.collab.workspace.application.port;

import com.collab.workspace.domain.server.ServerRole;

import java.util.List;
import java.util.Optional;

public interface RoleRepositoryPort {
    List<ServerRole> saveAll(List<ServerRole> roles);

    Optional<ServerRole> findById(Long roleId);

    List<ServerRole> findByServerId(Long serverId);
}
