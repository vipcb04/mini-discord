package com.collab.messaging.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Maps to MySQL database `messaging_core`, table `message_reactions`.
 * Unique constraint prevents duplicate (message_id, user_id, emoji) rows.
 */
@Entity
@Table(
        name = "message_reactions",
        catalog = "messaging_core",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_message_reaction_user_emoji",
                columnNames = {"messageId", "userId", "emoji"}
        ),
        indexes = @Index(name = "idx_reactions_message_id", columnList = "messageId")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageReactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long messageId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, length = 16)
    private String emoji;

    @Column(nullable = false)
    private Instant createdAt;
}
