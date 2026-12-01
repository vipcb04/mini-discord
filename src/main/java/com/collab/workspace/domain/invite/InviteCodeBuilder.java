package com.collab.workspace.domain.invite;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Pattern: BUILDER | Role: Builder | Why: Constructs InviteCode products fluently and validates all invariants at build time.
 */
public final class InviteCodeBuilder {
    private static final Pattern VALID_CODE = Pattern.compile("[A-HJ-NP-Z2-9]{6}");

    private final CodeGenerator codeGenerator;
    private final Clock clock;
    private Long serverId;
    private Long createdBy;
    private Instant expiresAt;
    private Integer maxUses;
    private String code;

    public InviteCodeBuilder() {
        this(new RandomInviteCodeGenerator(), Clock.systemUTC());
    }

    public InviteCodeBuilder(CodeGenerator codeGenerator, Clock clock) {
        this.codeGenerator = Objects.requireNonNull(codeGenerator, "codeGenerator must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public InviteCodeBuilder forServer(Long serverId) {
        this.serverId = serverId;
        return this;
    }

    public InviteCodeBuilder createdBy(Long createdBy) {
        this.createdBy = createdBy;
        return this;
    }

    public InviteCodeBuilder expiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
        return this;
    }

    public InviteCodeBuilder maxUses(int maxUses) {
        this.maxUses = maxUses;
        return this;
    }

    public InviteCodeBuilder withCode(String code) {
        this.code = code;
        return this;
    }

    public InviteCode build() {
        if (serverId == null) {
            throw new InvalidInviteException("serverId is required");
        }
        if (createdBy == null) {
            throw new InvalidInviteException("createdBy is required");
        }
        if (maxUses != null && maxUses <= 0) {
            throw new InvalidInviteException("maxUses must be greater than zero");
        }

        Instant now = clock.instant();
        if (expiresAt != null && !expiresAt.isAfter(now)) {
            throw new InvalidInviteException("expiresAt must be in the future");
        }

        String resolvedCode = code == null ? codeGenerator.generate() : code;
        if (resolvedCode == null || !VALID_CODE.matcher(resolvedCode).matches()) {
            throw new InvalidInviteException("code must be six characters from A-Z and 2-9, excluding O and I");
        }

        return new InviteCode(resolvedCode, serverId, createdBy, expiresAt, maxUses, 0, 0L);
    }
}
