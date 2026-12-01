package com.collab.workspace.application.port;

import java.time.Instant;
import java.util.List;

public interface MemberRepositoryPort {
    void addMember(Long serverId, Long userId, Instant joinedAt);

    boolean existsMember(Long serverId, Long userId);

    void assignRole(Long serverId, Long userId, Long roleId);

    void revokeRole(Long serverId, Long userId, Long roleId);

    List<Long> findRoleMasks(Long serverId, Long userId);

    List<MemberRolePermission> findRolePermissions(Long serverId, Long userId);

    List<Long> findMemberIdsByRole(Long serverId, Long roleId);

    default List<Long> findServerIdsByMemberId(Long userId) {
        throw new UnsupportedOperationException("Member server listing is not implemented");
    }

    default List<Long> findMemberIdsByServerId(Long serverId) {
        throw new UnsupportedOperationException("Server member listing is not implemented");
    }
}
