package com.collab.messaging.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Maps to MySQL database `messaging_core`, table `messages`.
 * Primary key uses 64-bit Snowflake ID for fast Cursor-based Pagination (no OFFSET).
 */
@Entity
@Table(name = "messages", catalog = "messaging_core", indexes = {
        @Index(name = "idx_messages_channel_id_desc", columnList = "channelId, id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageEntity {

    @Id
    private Long id;

    @Column(nullable = false)
    private Long channelId;

    @Column(nullable = false)
    private Long senderId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private boolean edited;

    @Column(nullable = false)
    private boolean pinned;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;
}
