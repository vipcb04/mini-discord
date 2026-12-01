package com.collab.workspace.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.collab.workspace.application.port.MemberRolePermission;

import java.util.List;

public interface SpringDataMemberRoleRepository extends JpaRepository<MemberRoleJpaEntity, MemberRoleId> {
    boolean existsByIdServerIdAndIdUserId(Long serverId, Long userId);

    @Query("""
            select role.permissions
            from MemberRoleJpaEntity assignment, WorkspaceRoleEntity role
            where assignment.id.serverId = :serverId
              and assignment.id.userId = :userId
              and role.serverId = assignment.id.serverId
              and role.id = assignment.id.roleId
            """)
    List<Long> findPermissionMasks(@Param("serverId") Long serverId, @Param("userId") Long userId);

    @Query("""
            select new com.collab.workspace.application.port.MemberRolePermission(
                assignment.id.roleId, role.permissions
            )
            from MemberRoleJpaEntity assignment, WorkspaceRoleEntity role
            where assignment.id.serverId = :serverId
              and assignment.id.userId = :userId
              and role.serverId = assignment.id.serverId
              and role.id = assignment.id.roleId
            """)
    List<MemberRolePermission> findRolePermissions(
            @Param("serverId") Long serverId,
            @Param("userId") Long userId
    );

    @Query("""
            select assignment.id.userId
            from MemberRoleJpaEntity assignment
            where assignment.id.serverId = :serverId
              and assignment.id.roleId = :roleId
            order by assignment.id.userId
            """)
    List<Long> findUserIdsByServerIdAndRoleId(
            @Param("serverId") Long serverId,
            @Param("roleId") Long roleId
    );
}
