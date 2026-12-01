package com.collab.engagement.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * [MEMBER 3 - DATABASE EXAMPLE]
 * Notice `catalog = "presence_integration"` -> maps directly to MySQL database `presence_integration`.
 */
@Entity
@Table(name = "attachments", catalog = "presence_integration")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttachmentEntity {

    @Id
    private Long id;

    @Column(nullable = false)
    private Long uploaderId;

    @Column
    private Long channelId;

    @Column
    private Long messageId;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false, length = 500)
    private String storageKey;

    @Column(nullable = false)
    private Instant createdAt;
}
