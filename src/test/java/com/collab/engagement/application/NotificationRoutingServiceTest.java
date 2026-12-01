package com.collab.engagement.application;

import com.collab.engagement.application.port.NotificationDeliveryPort;
import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.presence.DoNotDisturbPresence;
import com.collab.engagement.domain.presence.OfflinePresence;
import com.collab.engagement.domain.presence.OnlinePresence;
import com.collab.engagement.infrastructure.notification.DndNotificationStrategy;
import com.collab.engagement.infrastructure.notification.OfflineEmailNotificationStrategy;
import com.collab.engagement.infrastructure.notification.RealtimeNotificationStrategy;
import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.PermissionQueryPort;
import com.collab.workspace.application.WorkspaceQueryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NotificationRoutingServiceTest {
    private static final Long CHANNEL_ID = 100L;
    private static final Long SERVER_ID = 10L;
    private static final Long USER_ID = 20L;

    private PresenceService presenceService;
    private WorkspaceQueryPort workspaceQuery;
    private PermissionQueryPort permissionQuery;
    private NotificationDeliveryPort deliveryPort;
    private JavaMailSender mailSender;
    private NotificationRoutingService routingService;

    @BeforeEach
    void setUp() {
        presenceService = mock(PresenceService.class);
        workspaceQuery = mock(WorkspaceQueryPort.class);
        permissionQuery = mock(PermissionQueryPort.class);
        deliveryPort = mock(NotificationDeliveryPort.class);
        mailSender = mock(JavaMailSender.class);

        when(workspaceQuery.getChannelInfo(CHANNEL_ID))
                .thenReturn(new WorkspaceQueryPort.ChannelMetadata(CHANNEL_ID, SERVER_ID, "general", null, 0));
        when(workspaceQuery.isServerMember(SERVER_ID, USER_ID)).thenReturn(true);
        when(permissionQuery.hasPermission(USER_ID, CHANNEL_ID, PermissionBit.VIEW_CHANNEL)).thenReturn(true);
        when(presenceService.incrementMentionCount(USER_ID, SERVER_ID, CHANNEL_ID)).thenReturn(1L);
        when(presenceService.getMentionCount(USER_ID)).thenReturn(1L);
        when(presenceService.isViewingChannel(USER_ID, CHANNEL_ID)).thenReturn(false);
        when(workspaceQuery.getUserContact(USER_ID))
                .thenReturn(new WorkspaceQueryPort.UserContact(USER_ID, "user@example.test", "User"));

        List<NotificationRoutingStrategy> strategies = List.of(
                new RealtimeNotificationStrategy(deliveryPort, presenceService),
                new DndNotificationStrategy(),
                new OfflineEmailNotificationStrategy(mailSender, workspaceQuery, "noreply@example.test"));
        routingService = new NotificationRoutingService(
                presenceService, workspaceQuery, permissionQuery, deliveryPort, strategies);
    }

    @Test
    void onlineMentionRoutesToastWhenRecipientIsNotViewingChannel() {
        when(presenceService.state(USER_ID)).thenReturn(new OnlinePresence());

        routingService.onMentionDetected(300L, CHANNEL_ID, List.of(USER_ID), "hello");

        verify(deliveryPort).deliver(eq(USER_ID), argThat(notification -> "MENTION_COUNT".equals(notification.type())));
        verify(deliveryPort).deliver(eq(USER_ID), argThat(notification -> "MENTION".equals(notification.type())));
    }

    @Test
    void dndMentionUpdatesCountWithoutSendingToast() {
        when(presenceService.state(USER_ID)).thenReturn(new DoNotDisturbPresence());

        routingService.onMentionDetected(300L, CHANNEL_ID, List.of(USER_ID), "hello");

        verify(deliveryPort).deliver(eq(USER_ID), argThat(notification -> "MENTION_COUNT".equals(notification.type())));
        verify(deliveryPort, never()).deliver(eq(USER_ID), argThat(notification -> "MENTION".equals(notification.type())));
    }

    @Test
    void offlineMentionUsesEmailFallback() {
        when(presenceService.state(USER_ID)).thenReturn(new OfflinePresence());

        routingService.onMentionDetected(300L, CHANNEL_ID, List.of(USER_ID), "hello");

        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void mentionInCurrentlyViewedChannelUpdatesCountWithoutSendingToast() {
        when(presenceService.isViewingChannel(USER_ID, CHANNEL_ID)).thenReturn(true);

        routingService.onMentionDetected(300L, CHANNEL_ID, List.of(USER_ID), "hello");

        verify(presenceService).incrementMentionCount(USER_ID, SERVER_ID, CHANNEL_ID);
        verify(deliveryPort).deliver(eq(USER_ID), argThat(notification -> "MENTION_COUNT".equals(notification.type())));
        verify(deliveryPort, never()).deliver(eq(USER_ID), argThat(notification -> "MENTION".equals(notification.type())));
    }
}
