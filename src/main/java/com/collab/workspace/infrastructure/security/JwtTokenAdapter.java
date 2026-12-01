package com.collab.workspace.infrastructure.security;

import com.collab.workspace.application.InvalidTokenException;
import com.collab.workspace.application.port.TokenIssuerPort;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Date;

@Component
public class JwtTokenAdapter implements TokenIssuerPort {
    private final SecretKey key;
    private final Duration accessTokenLifetime;
    private final Clock clock;

    @Autowired
    public JwtTokenAdapter(
            @Value("${workspace.jwt.secret}") String secret,
            @Value("${workspace.jwt.expiration-minutes:15}") long expirationMinutes
    ) {
        this(secret, expirationMinutes, Clock.systemUTC());
    }

    JwtTokenAdapter(String secret, long expirationMinutes, Clock clock) {
        if (expirationMinutes <= 0) {
            throw new IllegalArgumentException("JWT expiration must be positive");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenLifetime = Duration.ofMinutes(expirationMinutes);
        this.clock = clock;
    }

    @Override
    public String issue(Long userId) {
        Date issuedAt = Date.from(clock.instant());
        Date expiresAt = Date.from(clock.instant().plus(accessTokenLifetime));
        return Jwts.builder()
                .subject(userId.toString())
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    @Override
    public Long verifyAndGetUserId(String token) {
        try {
            String subject = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
            return Long.valueOf(subject);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new InvalidTokenException();
        }
    }
}
