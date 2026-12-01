package com.collab.messaging.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "message_attachments",
        catalog = "messaging_core",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_message_attachment",
                columnNames = {"messageId", "fileId"}
        ),
        indexes = @Index(name = "idx_message_attachments_file_id", columnList = "fileId")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageAttachmentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long messageId;

    @Column(nullable = false)
    private Long fileId;
}
