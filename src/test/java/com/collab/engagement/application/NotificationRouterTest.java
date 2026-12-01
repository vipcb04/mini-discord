package com.collab.engagement.application;

import com.collab.engagement.domain.NotificationRoutingStrategy;
import com.collab.engagement.domain.PresenceStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.*;

class NotificationRouterTest {
    @Test
    void skipsToastWhenRecipientIsAlreadyViewingMentionChannel() {
        PresenceService presence = mock(PresenceService.class);
        NotificationRoutingStrategy strategy = mock(NotificationRoutingStrategy.class);
        when(presence.get(12L)).thenReturn(
                new PresenceService.PresenceSnapshot(12L, PresenceStatus.ONLINE, 31L)
        );

        new NotificationRouter(presence, List.of(strategy)).route(12L, 31L, "hello");

        verifyNoInteractions(strategy);
    }

    @Test
    void dispatchesToMatchingStrategyWhenRecipientViewsAnotherChannel() {
        PresenceService presence = mock(PresenceService.class);
        NotificationRoutingStrategy strategy = mock(NotificationRoutingStrategy.class);
        when(presence.get(12L)).thenReturn(
                new PresenceService.PresenceSnapshot(12L, PresenceStatus.ONLINE, 32L)
        );
        when(strategy.supports(PresenceStatus.ONLINE, false)).thenReturn(true);

        new NotificationRouter(presence, List.of(strategy)).route(12L, 31L, "hello");

        verify(strategy).dispatch(12L, 31L, "hello");
    }
}
