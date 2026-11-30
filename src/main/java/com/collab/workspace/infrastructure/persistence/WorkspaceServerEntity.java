package com.collab.workspace.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * [MEMBER 1 - DATABASE EXAMPLE]
 * Notice `catalog = "workspace_iam"` -> maps directly to MySQL database `workspace_iam`.
 */
@Entity
@Table(name = "servers", catalog = "workspace_iam")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkspaceServerEntity {

    @Id
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false)
    private Instant createdAt;
}
