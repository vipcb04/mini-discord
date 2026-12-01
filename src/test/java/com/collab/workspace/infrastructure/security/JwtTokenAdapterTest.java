package com.collab.workspace.infrastructure.security;

import com.collab.workspace.application.InvalidTokenException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenAdapterTest {
    private static final String SECRET = "a-secret-key-that-is-at-least-32-bytes-long";
    private static final Instant NOW = Instant.parse("2026-11-30T00:00:00Z");

    @Test
    @DisplayName("JWT HS256 có subject là userId và hết hạn sau 15 phút")
    void issuesAndVerifiesFifteenMinuteToken() {
        JwtTokenAdapter adapter = new JwtTokenAdapter(
                SECRET,
                15,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        String token = adapter.issue(42L);

        assertThat(adapter.verifyAndGetUserId(token)).isEqualTo(42L);
        assertThatThrownBy(() -> new JwtTokenAdapter(
                SECRET,
                15,
                Clock.fixed(NOW.plusSeconds(901), ZoneOffset.UTC)
        ).verifyAndGetUserId(token)).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    @DisplayName("Chữ ký sai hoặc token hết hạn không được chấp nhận")
    void rejectsTamperedAndExpiredTokens() {
        JwtTokenAdapter issuer = new JwtTokenAdapter(SECRET, 15, Clock.fixed(NOW, ZoneOffset.UTC));
        String token = issuer.issue(42L);
        JwtTokenAdapter verifier = new JwtTokenAdapter(
                "another-secret-key-that-is-at-least-32-bytes-long",
                15,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> verifier.verifyAndGetUserId(token))
                .isInstanceOf(InvalidTokenException.class);
        assertThatThrownBy(() -> new JwtTokenAdapter(
                SECRET,
                15,
                Clock.fixed(NOW.plusSeconds(901), ZoneOffset.UTC)
        ).verifyAndGetUserId(token)).isInstanceOf(InvalidTokenException.class);
    }
}
