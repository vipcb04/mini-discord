package com.collab.messaging.domain;

import com.collab.messaging.domain.moderation.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ModerationChainTest {

    private ModerationHandler buildChain(
            boolean muted,
            long slowmodeRemaining,
            boolean canSend,
            List<String> bannedWords
    ) {
        ModerationHandler head = new MuteCheckHandler((ch, u) -> muted);
        head.linkWith(new SlowmodeRateLimitHandler((ch, u) -> slowmodeRemaining))
                .linkWith(new PermissionCheckHandler((u, ch) -> canSend))
                .linkWith(new AutoModFilterHandler(bannedWords))
                .linkWith(new MentionParserHandler());
        return head;
    }

    @Test
    void rejectsMutedUserFirst() {
        ModerationHandler chain = buildChain(true, 0, true, List.of("badword"));
        var ctx = new ModerationHandler.MessageContext(1L, 10L, 100L, "Hello");
        var result = chain.handle(ctx);
        assertThat(result.allowed()).isFalse();
        assertThat(result.code()).isEqualTo("USER_MUTED");
    }

    @Test
    void rejectsWhenSlowmodeCooldownIsActive() {
        ModerationHandler chain = buildChain(false, 7, true, List.of("badword"));
        var ctx = new ModerationHandler.MessageContext(1L, 10L, 100L, "Hello");
        var result = chain.handle(ctx);
        assertThat(result.allowed()).isFalse();
        assertThat(result.code()).isEqualTo("SLOWMODE_ACTIVE");
        assertThat(result.reason()).contains("7");
    }

    @Test
    void rejectsWhenUserLacksSendPermission() {
        ModerationHandler chain = buildChain(false, 0, false, List.of("badword"));
        var ctx = new ModerationHandler.MessageContext(1L, 10L, 100L, "Hello");
        var result = chain.handle(ctx);
        assertThat(result.allowed()).isFalse();
        assertThat(result.code()).isEqualTo("FORBIDDEN");
    }

    @Test
    void rejectsBannedWordCaseInsensitively() {
        ModerationHandler chain = buildChain(false, 0, true, List.of("spam-link"));
        var ctx = new ModerationHandler.MessageContext(1L, 10L, 100L, "Check this SPAM-LINK now!");
        var result = chain.handle(ctx);
        assertThat(result.allowed()).isFalse();
        assertThat(result.code()).isEqualTo("AUTOMOD_BLOCKED");
    }

    @Test
    void passesValidMessageAndExtractsDistinctMentionsExcludingSelf() {
        ModerationHandler chain = buildChain(false, 0, true, List.of("spam-link"));
        var ctx = new ModerationHandler.MessageContext(1L, 10L, 100L, "Hi @20 and @30 and @20 and @10!");
        var result = chain.handle(ctx);
        assertThat(result.allowed()).isTrue();
        assertThat(ctx.mentionedUserIds()).containsExactly(20L, 30L);
    }
}
