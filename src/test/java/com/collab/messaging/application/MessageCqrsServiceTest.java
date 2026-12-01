package com.collab.messaging.application;

import com.collab.engagement.application.port.FileAttachmentPort;
import com.collab.messaging.application.port.MessageRepositoryPort;
import com.collab.messaging.application.port.MessagingEventPublisherPort;
import com.collab.messaging.application.port.ModerationStatePort;
import com.collab.messaging.application.port.RealtimeBroadcastPort;
import com.collab.messaging.domain.MessagingDomainException;
import com.collab.shared.kernel.PermissionBit;
import com.collab.shared.kernel.SnowflakeIdGenerator;
import com.collab.workspace.application.PermissionQueryPort;
import com.collab.workspace.application.WorkspaceQueryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MessageCqrsServiceTest {

    private MessageRepositoryPort messageRepository;
    private FileAttachmentPort fileAttachmentPort;
    private ModerationStatePort moderationState;
    private RealtimeBroadcastPort realtimeBroadcast;
    private MessagingEventPublisherPort eventPublisher;
    private PermissionQueryPort permissionQuery;
    private WorkspaceQueryPort workspaceQuery;
    private MessageCommandService commandService;
    private MessageQueryService queryService;

    @BeforeEach
    void setUp() {
        messageRepository = mock(MessageRepositoryPort.class);
        fileAttachmentPort = mock(FileAttachmentPort.class);
        when(fileAttachmentPort.validateAttachments(anyList())).thenReturn(List.of());
        when(fileAttachmentPort.validateOwnedAttachments(anyLong(), anyList())).thenReturn(List.of());
        moderationState = mock(ModerationStatePort.class);
        realtimeBroadcast = mock(RealtimeBroadcastPort.class);
        eventPublisher = mock(MessagingEventPublisherPort.class);
        permissionQuery = mock(PermissionQueryPort.class);
        workspaceQuery = mock(WorkspaceQueryPort.class);

        when(workspaceQuery.getChannelInfo(100L))
                .thenReturn(new WorkspaceQueryPort.ChannelMetadata(100L, 10L, "general", null, 0));
        when(permissionQuery.hasPermission(anyLong(), eq(100L), any(PermissionBit.class))).thenReturn(true);

        commandService = new MessageCommandService(
                messageRepository,
                fileAttachmentPort,
                moderationState,
                realtimeBroadcast,
                eventPublisher,
                permissionQuery,
                workspaceQuery,
                new SnowflakeIdGenerator(1),
                List.of("spam-link")
        );
        queryService = new MessageQueryService(messageRepository, permissionQuery, 20);
    }

    @Test
    void sendsMessageBroadcastsViaRedisAndPublishesMentionEvent() {
        when(messageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var outcome = commandService.sendOrExecuteCommand(100L, 1L, "Hello @2 ||secret||");

        assertThat(outcome.isCommand()).isFalse();
        assertThat(outcome.message().renderedContent()).isEqualTo("Hello [[MENTION:2]] [[SPOILER:secret]]");
        verify(realtimeBroadcast).broadcastToChannel(eq(100L), argThat(p -> "MESSAGE_CREATED".equals(p.eventType())));
        verify(eventPublisher).publishMessageCreated(any());
        verify(eventPublisher).publishMentionDetected(argThat(e -> e.targetUserIds().equals(List.of(2L))));
    }

    @Test
    void blocksAutoModViolationBeforeSaving() {
        assertThatThrownBy(() -> commandService.sendOrExecuteCommand(100L, 1L, "Free spam-link here"))
                .isInstanceOf(MessagingDomainException.class)
                .hasMessageContaining("AutoMod");
        verify(messageRepository, never()).save(any());
    }

    @Test
    void queryServiceReturnsChronologicalCursorPageWithHasMore() {
        Instant now = Instant.now();
        // Descending Snowflake IDs returned by repository (limit + 1 = 3 rows for pageSize = 2)
        when(messageRepository.findChannelMessagesBefore(100L, null, 3)).thenReturn(List.of(
                new MessageRepositoryPort.StoredMessage(300L, 100L, 1L, "Newest", false, now, now),
                new MessageRepositoryPort.StoredMessage(200L, 100L, 1L, "Middle", true, now, now),
                new MessageRepositoryPort.StoredMessage(100L, 100L, 1L, "Oldest", false, now, now)
        ));
        when(messageRepository.findReactionsByMessageIds(List.of(300L, 200L))).thenReturn(Map.of());
        when(messageRepository.findFileIdsByMessageIds(List.of(300L, 200L))).thenReturn(Map.of());

        var page = queryService.getChannelHistory(100L, 1L, null, 2);

        assertThat(page.hasMore()).isTrue();
        assertThat(page.nextCursor()).isEqualTo(200L);
        assertThat(page.messages()).extracting(m -> m.id()).containsExactly(200L, 300L);
        assertThat(page.messages().get(0).renderedContent()).endsWith("(đã chỉnh sửa)");
    }
}
