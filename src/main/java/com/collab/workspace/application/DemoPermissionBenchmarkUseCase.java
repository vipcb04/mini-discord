package com.collab.workspace.application;

import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.application.port.PermissionCacheMetricsPort;
import com.collab.workspace.application.port.ServerRepositoryPort;
import com.collab.workspace.application.port.UserRepositoryPort;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.server.Server;
import com.collab.workspace.domain.user.User;

import java.util.Arrays;
import java.util.Objects;

public final class DemoPermissionBenchmarkUseCase {
    private static final int ITERATIONS = 1_000;
    private static final String DEMO_OWNER_EMAIL = "tv1@demo.com";
    private static final String DEMO_MEMBER_EMAIL = "tv2@demo.com";
    private static final String DEMO_SERVER_NAME = "Demo";
    private static final String BENCHMARK_CHANNEL_NAME = "general";

    private final UserRepositoryPort users;
    private final ServerRepositoryPort servers;
    private final ChannelRepositoryPort channels;
    private final PermissionQueryPort permissions;
    private final PermissionCacheMetricsPort cacheMetrics;

    public DemoPermissionBenchmarkUseCase(
            UserRepositoryPort users,
            ServerRepositoryPort servers,
            ChannelRepositoryPort channels,
            PermissionQueryPort permissions,
            PermissionCacheMetricsPort cacheMetrics
    ) {
        this.users = Objects.requireNonNull(users);
        this.servers = Objects.requireNonNull(servers);
        this.channels = Objects.requireNonNull(channels);
        this.permissions = Objects.requireNonNull(permissions);
        this.cacheMetrics = Objects.requireNonNull(cacheMetrics);
    }

    public BenchmarkResult execute() {
        User owner = users.findByEmail(DEMO_OWNER_EMAIL)
                .orElseThrow(() -> new WorkspaceResourceNotFoundException("Demo owner", null));
        User member = users.findByEmail(DEMO_MEMBER_EMAIL)
                .orElseThrow(() -> new WorkspaceResourceNotFoundException("Demo member", null));
        Server server = servers.findByOwnerIdAndName(owner.id(), DEMO_SERVER_NAME)
                .orElseThrow(() -> new WorkspaceResourceNotFoundException("Demo server", null));
        ChannelData channel = channels.findByServerId(server.id()).stream()
                .filter(candidate -> BENCHMARK_CHANNEL_NAME.equals(candidate.name()))
                .findFirst()
                .orElseThrow(() -> new WorkspaceResourceNotFoundException("Demo benchmark channel", null));

        PermissionCacheMetricsPort.CacheSnapshot before = cacheMetrics.snapshot();
        long[] durationsNanos = new long[ITERATIONS];
        long totalNanos = 0L;
        for (int index = 0; index < ITERATIONS; index++) {
            long start = System.nanoTime();
            permissions.hasPermission(member.id(), channel.id(), PermissionBit.VIEW_CHANNEL);
            long elapsed = System.nanoTime() - start;
            durationsNanos[index] = elapsed;
            totalNanos += elapsed;
        }
        PermissionCacheMetricsPort.CacheSnapshot after = cacheMetrics.snapshot();
        Arrays.sort(durationsNanos);

        long hitDelta = after.hits() - before.hits();
        long missDelta = after.misses() - before.misses();
        long cacheChecks = hitDelta + missDelta;
        double cacheHitRatio = cacheChecks == 0 ? 0.0 : (double) hitDelta / cacheChecks;
        int p95Index = (int) Math.ceil(ITERATIONS * 0.95) - 1;

        return new BenchmarkResult(
                ITERATIONS,
                totalNanos / (double) ITERATIONS / 1_000.0,
                durationsNanos[p95Index] / 1_000.0,
                cacheHitRatio
        );
    }

    public record BenchmarkResult(
            int iterations,
            double averageMicros,
            double p95Micros,
            double cacheHitRatio
    ) {
    }
}
