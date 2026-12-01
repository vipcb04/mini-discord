package com.collab.workspace.domain.invite;

import java.security.SecureRandom;

/**
 * Generates six-character invite codes without ambiguous characters.
 */
public final class RandomInviteCodeGenerator implements CodeGenerator {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;

    private final SecureRandom random;

    public RandomInviteCodeGenerator() {
        this(new SecureRandom());
    }

    RandomInviteCodeGenerator(SecureRandom random) {
        this.random = random;
    }

    @Override
    public String generate() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int index = 0; index < CODE_LENGTH; index++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
