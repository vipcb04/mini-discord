package com.collab.messaging.domain;

import com.collab.messaging.domain.command.CommandInvoker;
import com.collab.messaging.domain.command.SlashCommandGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class SlashCommandTest {

    private SlashCommandGateway gateway;
    private CommandInvoker invoker;

    @BeforeEach
    void setUp() {
        gateway = mock(SlashCommandGateway.class);
        when(gateway.canManageMessages(1L, 100L)).thenReturn(true);
        invoker = CommandInvoker.defaults(gateway);
    }

    @Test
    void executesClearCommand() {
        when(gateway.deleteLatestMessages(100L, 15)).thenReturn(12);
        var result = invoker.dispatch(10L, 1L, 100L, "/clear 15");
        assertThat(result.success()).isTrue();
        assertThat(result.message()).contains("12");
        verify(gateway).deleteLatestMessages(100L, 15);
    }

    @Test
    void executesSlowmodeAndSupportsUndo() {
        when(gateway.getSlowmodeSeconds(100L)).thenReturn(3);
        var exec = invoker.dispatch(10L, 1L, 100L, "/slowmode 10");
        assertThat(exec.success()).isTrue();
        verify(gateway).setSlowmodeSeconds(100L, 10);

        var undo = invoker.dispatch(10L, 1L, 100L, "/undo-slowmode");
        assertThat(undo.success()).isTrue();
        verify(gateway).setSlowmodeSeconds(100L, 3);
    }

    @Test
    void executesMuteAndUnmuteAsUndo() {
        var mute = invoker.dispatch(10L, 1L, 100L, "/mute @42 120");
        assertThat(mute.success()).isTrue();
        assertThat(mute.targetUserId()).isEqualTo(42L);
        assertThat(mute.moderationAction()).isEqualTo("MUTE");
        verify(gateway).muteUser(100L, 42L, 120L);

        var unmute = invoker.dispatch(10L, 1L, 100L, "/unmute @42");
        assertThat(unmute.success()).isTrue();
        assertThat(unmute.targetUserId()).isEqualTo(42L);
        assertThat(unmute.moderationAction()).isEqualTo("UNMUTE");
        verify(gateway).unmuteUser(100L, 42L);
    }

    @Test
    void rejectsUnauthorizedMember() {
        when(gateway.canManageMessages(2L, 100L)).thenReturn(false);
        var result = invoker.dispatch(10L, 2L, 100L, "/clear 5");
        assertThat(result.success()).isFalse();
        verify(gateway, never()).deleteLatestMessages(anyLong(), anyInt());
    }
}
