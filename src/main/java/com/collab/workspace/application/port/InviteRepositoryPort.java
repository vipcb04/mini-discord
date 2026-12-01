package com.collab.workspace.application.port;

import com.collab.workspace.domain.invite.InviteCode;

import java.util.List;
import java.util.Optional;

public interface InviteRepositoryPort {
    InviteCode save(InviteCode invite);

    Optional<InviteCode> findByCode(String code);

    boolean existsByCode(String code);

    List<InviteCode> findByServerId(Long serverId);
}
