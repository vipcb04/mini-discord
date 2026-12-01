package com.collab.messaging.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Stores 1-on-1 Direct Message (DM) conversations in `messaging_core.dm_conversations`.
 * Invariant: userAId < userBId so each user pair has at most one DM channel ID.
 */
@Entity
@Table(
        name = "dm_conversations",
        catalog = "messaging_core",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_dm_user_pair",
                columnNames = {"userAId", "userBId"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DmConversationEntity {

    @Id
    private Long id; // Snowflake ID reused as channelId for messages & WebSocket topics

    @Column(nullable = false)
    private Long userAId;

    @Column(nullable = false)
    private Long userBId;

    @Column(nullable = false)
    private Instant createdAt;
}
