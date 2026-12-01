package com.collab.workspace.infrastructure.security;

import com.collab.workspace.application.port.InviteRepositoryPort;
import com.collab.workspace.domain.invite.InviteCode;
import com.collab.workspace.domain.invite.InviteCodeGenerationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecureRandomCodeGeneratorTest {

    @Test
    @DisplayName("Generator thử lại tối đa năm lần khi mã đã tồn tại")
    void retriesDuplicateCodesUpToFiveTimes() {
        AtomicInteger checks = new AtomicInteger();
        InviteRepositoryPort repository = repositoryForCollisions(checks, false);
        SecureRandom random = deterministicRandom();
        SecureRandomCodeGenerator generator = new SecureRandomCodeGenerator(random, repository);

        assertThat(generator.generate()).isEqualTo("AAAAAA");
        assertThat(checks).hasValue(5);
    }

    @Test
    @DisplayName("Generator báo lỗi nếu cả năm mã sinh ra đều bị trùng")
    void failsAfterFiveDuplicateCodes() {
        AtomicInteger checks = new AtomicInteger();
        SecureRandomCodeGenerator generator = new SecureRandomCodeGenerator(
                deterministicRandom(),
                repositoryForCollisions(checks, true)
        );

        assertThatThrownBy(generator::generate)
                .isInstanceOf(InviteCodeGenerationException.class);
        assertThat(checks).hasValue(5);
    }

    private static SecureRandom deterministicRandom() {
        return new SecureRandom() {
            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };
    }

    private static InviteRepositoryPort repositoryForCollisions(AtomicInteger checks, boolean alwaysExists) {
        return new InviteRepositoryPort() {
            @Override
            public InviteCode save(InviteCode invite) {
                return invite;
            }

            @Override
            public Optional<InviteCode> findByCode(String code) {
                return Optional.empty();
            }

            @Override
            public boolean existsByCode(String code) {
                int attempt = checks.incrementAndGet();
                return alwaysExists || attempt < 5;
            }

            @Override
            public List<InviteCode> findByServerId(Long serverId) {
                return List.of();
            }
        };
    }
}
