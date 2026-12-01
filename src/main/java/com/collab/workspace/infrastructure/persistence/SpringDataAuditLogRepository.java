package com.collab.workspace.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SpringDataAuditLogRepository extends JpaRepository<AuditLogJpaEntity, Long> {
    @Query(value = """
            SELECT *
            FROM server_audit_log
            WHERE server_id = :serverId
              AND (:beforeId IS NULL OR id < :beforeId)
            ORDER BY id DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<AuditLogJpaEntity> findBeforeId(
            @Param("serverId") Long serverId,
            @Param("beforeId") Long beforeId,
            @Param("limit") int limit
    );
}
