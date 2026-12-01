package com.collab.workspace.application.port;

import com.collab.workspace.domain.server.Server;

import java.util.List;
import java.util.Optional;

public interface ServerRepositoryPort {
    Server save(Server server);

    Optional<Server> findById(Long serverId);

    Optional<Server> findByOwnerIdAndName(Long ownerId, String name);

    List<Server> findByMemberId(Long userId);
}
