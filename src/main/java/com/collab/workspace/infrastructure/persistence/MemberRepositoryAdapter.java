package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.application.port.MemberRepositoryPort;
import com.collab.workspace.application.port.MemberRolePermission;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public class MemberRepositoryAdapter implements MemberRepositoryPort {
    private final SpringDataServerMemberRepository members;
    private final SpringDataMemberRoleRepository memberRoles;

    public MemberRepositoryAdapter(
            SpringDataServerMemberRepository members,
            SpringDataMemberRoleRepository memberRoles
    ) {
        this.members = members;
        this.memberRoles = memberRoles;
    }

    @Override
    public void addMember(Long serverId, Long userId, Instant joinedAt) {
        ServerMemberId id = new ServerMemberId(serverId, userId);
        if (!members.existsById(id)) {
            members.save(new ServerMemberJpaEntity(serverId, userId, joinedAt));
        }
    }

    @Override
    public boolean existsMember(Long serverId, Long userId) {
        return members.existsById(new ServerMemberId(serverId, userId));
    }

    @Override
    public void assignRole(Long serverId, Long userId, Long roleId) {
        MemberRoleId id = new MemberRoleId(serverId, userId, roleId);
        if (!memberRoles.existsById(id)) {
            memberRoles.save(new MemberRoleJpaEntity(serverId, userId, roleId));
        }
    }

    @Override
    public void revokeRole(Long serverId, Long userId, Long roleId) {
        memberRoles.deleteById(new MemberRoleId(serverId, userId, roleId));
    }

    @Override
    public List<Long> findRoleMasks(Long serverId, Long userId) {
        return memberRoles.findPermissionMasks(serverId, userId);
    }

    @Override
    public List<MemberRolePermission> findRolePermissions(Long serverId, Long userId) {
        return memberRoles.findRolePermissions(serverId, userId);
    }

    @Override
    public List<Long> findMemberIdsByRole(Long serverId, Long roleId) {
        return memberRoles.findUserIdsByServerIdAndRoleId(serverId, roleId);
    }

    @Override
    public List<Long> findServerIdsByMemberId(Long userId) {
        return members.findAllByIdUserId(userId).stream()
                .map(member -> member.getId().getServerId())
                .toList();
    }

    @Override
    public List<Long> findMemberIdsByServerId(Long serverId) {
        return members.findAllByIdServerId(serverId).stream()
                .map(member -> member.getId().getUserId())
                .toList();
    }
}
