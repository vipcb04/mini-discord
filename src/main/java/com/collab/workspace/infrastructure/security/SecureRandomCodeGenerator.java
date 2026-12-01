package com.collab.workspace.infrastructure.security;

import com.collab.workspace.application.port.InviteRepositoryPort;
import com.collab.workspace.domain.invite.CodeGenerator;
import com.collab.workspace.domain.invite.InviteCodeGenerationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class SecureRandomCodeGenerator implements CodeGenerator {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;
    private static final int MAX_ATTEMPTS = 5;

    private final SecureRandom random;
    private final InviteRepositoryPort invites;

    @Autowired
    public SecureRandomCodeGenerator(InviteRepositoryPort invites) {
        this(new SecureRandom(), invites);
    }

    SecureRandomCodeGenerator(SecureRandom random, InviteRepositoryPort invites) {
        this.random = random;
        this.invites = invites;
    }

    @Override
    public String generate() {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String candidate = nextCode();
            if (!invites.existsByCode(candidate)) {
                return candidate;
            }
        }
        throw new InviteCodeGenerationException();
    }

    private String nextCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int index = 0; index < CODE_LENGTH; index++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
