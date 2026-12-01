package com.collab.workspace.domain.invite;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

/**
 * Pattern: BUILDER | Role: Director | Why: Provides reusable invite configurations while leaving required identity values to the caller.
 */
public final class InviteCodeDirector {
    private final CodeGenerator codeGenerator;
    private final Clock clock;

    public InviteCodeDirector() {
        this(new RandomInviteCodeGenerator(), Clock.systemUTC());
    }

    public InviteCodeDirector(CodeGenerator codeGenerator, Clock clock) {
        this.codeGenerator = Objects.requireNonNull(codeGenerator, "codeGenerator must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public InviteCodeBuilder oneDayTenUses() {
        return new InviteCodeBuilder(codeGenerator, clock)
                .expiresAt(clock.instant().plus(Duration.ofDays(1)))
                .maxUses(10);
    }

    public InviteCodeBuilder permanent() {
        return new InviteCodeBuilder(codeGenerator, clock);
    }
}
