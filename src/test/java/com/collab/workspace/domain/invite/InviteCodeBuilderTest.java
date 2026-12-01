package com.collab.workspace.domain.invite;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InviteCodeBuilderTest {
    private static final Instant NOW = Instant.parse("2026-11-30T00:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    @DisplayName("Builder tạo invite hợp lệ với code được truyền vào")
    void buildsValidInvite() {
        InviteCode invite = builder("ABC234")
                .forServer(10L)
                .createdBy(20L)
                .expiresAt(NOW.plusSeconds(60))
                .maxUses(3)
                .withCode("DEF567")
                .build();

        assertThat(invite.code()).isEqualTo("DEF567");
        assertThat(invite.serverId()).isEqualTo(10L);
        assertThat(invite.createdBy()).isEqualTo(20L);
        assertThat(invite.expiresAt()).isEqualTo(NOW.plusSeconds(60));
        assertThat(invite.maxUses()).isEqualTo(3);
        assertThat(invite.usedCount()).isZero();
        assertThat(invite.isUsable(NOW)).isTrue();
    }

    @Test
    @DisplayName("Thiếu serverId thì build ném InvalidInviteException")
    void requiresServerId() {
        assertThatThrownBy(() -> builder("ABC234")
                .createdBy(20L)
                .build())
                .isInstanceOf(InvalidInviteException.class);
    }

    @Test
    @DisplayName("maxUses bằng hoặc nhỏ hơn không hợp lệ")
    void rejectsNonPositiveMaxUses() {
        assertThatThrownBy(() -> builder("ABC234")
                .forServer(10L)
                .createdBy(20L)
                .maxUses(0)
                .build())
                .isInstanceOf(InvalidInviteException.class);
        assertThatThrownBy(() -> builder("ABC234")
                .forServer(10L)
                .createdBy(20L)
                .maxUses(-1)
                .build())
                .isInstanceOf(InvalidInviteException.class);
    }

    @Test
    @DisplayName("expiresAt quá khứ hoặc bằng hiện tại không hợp lệ")
    void rejectsPastOrCurrentExpiration() {
        assertThatThrownBy(() -> builder("ABC234")
                .forServer(10L)
                .createdBy(20L)
                .expiresAt(NOW.minusSeconds(1))
                .build())
                .isInstanceOf(InvalidInviteException.class);
        assertThatThrownBy(() -> builder("ABC234")
                .forServer(10L)
                .createdBy(20L)
                .expiresAt(NOW)
                .build())
                .isInstanceOf(InvalidInviteException.class);
    }

    @Test
    @DisplayName("Code sinh tự động có sáu ký tự trong bảng cho phép")
    void generatesCodeFromAllowedAlphabet() {
        InviteCode generated = new InviteCodeBuilder(() -> "ABCD23", CLOCK)
                .forServer(10L)
                .createdBy(20L)
                .build();

        Set<Character> allowed = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".chars()
                .mapToObj(character -> (char) character)
                .collect(java.util.stream.Collectors.toSet());

        assertThat(generated.code()).hasSize(6);
        assertThat(generated.code().chars().mapToObj(character -> (char) character))
                .allMatch(allowed::contains);
    }

    @Test
    @DisplayName("Consume ném lỗi tương ứng khi invite hết hạn hoặc hết lượt")
    void consumeRejectsExpiredAndExhaustedInvites() {
        InviteCode expiring = builder("ABC234")
                .forServer(10L)
                .createdBy(20L)
                .expiresAt(NOW.plusSeconds(10))
                .build();
        assertThatThrownBy(() -> expiring.consume(NOW.plusSeconds(10)))
                .isInstanceOf(InviteExpiredException.class);

        InviteCode limited = builder("ABC234")
                .forServer(10L)
                .createdBy(20L)
                .maxUses(1)
                .build();
        limited.consume(NOW);
        assertThat(limited.usedCount()).isEqualTo(1);
        assertThat(limited.isUsable(NOW)).isFalse();
        assertThatThrownBy(() -> limited.consume(NOW))
                .isInstanceOf(InviteExhaustedException.class);
    }

    @Test
    @DisplayName("Director tạo đúng preset một ngày mười lượt và vĩnh viễn")
    void directorBuildsExpectedPresets() {
        InviteCodeDirector director = new InviteCodeDirector(() -> "ABC234", CLOCK);
        InviteCode oneDay = director.oneDayTenUses()
                .forServer(10L)
                .createdBy(20L)
                .build();
        InviteCode permanent = director.permanent()
                .forServer(11L)
                .createdBy(21L)
                .build();

        assertThat(oneDay.expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(1)));
        assertThat(oneDay.maxUses()).isEqualTo(10);
        assertThat(permanent.expiresAt()).isNull();
        assertThat(permanent.maxUses()).isNull();
        permanent.consume(NOW);
        assertThat(permanent.usedCount()).isEqualTo(1);
    }

    private static InviteCodeBuilder builder(String generatedCode) {
        return new InviteCodeBuilder(() -> generatedCode, CLOCK);
    }
}
