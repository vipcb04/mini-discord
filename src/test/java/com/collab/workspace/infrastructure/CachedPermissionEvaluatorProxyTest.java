package com.collab.workspace.infrastructure;

import com.collab.workspace.application.PermissionMaskProvider;
import com.collab.workspace.application.port.PermissionCache;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalLong;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class CachedPermissionEvaluatorProxyTest {

    @Test
    @DisplayName("Cache miss gọi RealSubject một lần; hit không gọi; invalidate làm cache miss lại")
    void cachesMasksAndRecomputesAfterInvalidation() {
        FakePermissionCache cache = new FakePermissionCache();
        FakePermissionEvaluator realSubject = new FakePermissionEvaluator(
                PermissionBit.VIEW_CHANNEL.mask() | PermissionBit.SEND_MESSAGE.mask()
        );
        CachedPermissionEvaluatorProxy proxy = new CachedPermissionEvaluatorProxy(
                realSubject,
                cache,
                new SimpleMeterRegistry()
        );

        assertThat(proxy.hasPermission(10L, 20L, PermissionBit.SEND_MESSAGE)).isTrue();
        assertThat(proxy.hasPermission(10L, 20L, PermissionBit.SEND_MESSAGE)).isTrue();
        assertThat(realSubject.maskReads).hasValue(1);

        cache.invalidateChannel(20L);
        assertThat(proxy.hasPermission(10L, 20L, PermissionBit.SEND_MESSAGE)).isTrue();
        assertThat(realSubject.maskReads).hasValue(2);
    }

    @Test
    @DisplayName("Mask rỗng vẫn được cache và timer ghi nhận permission check")
    void cachesZeroMaskAndMeasuresChecks() {
        FakePermissionCache cache = new FakePermissionCache();
        FakePermissionEvaluator realSubject = new FakePermissionEvaluator(0L);
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CachedPermissionEvaluatorProxy proxy = new CachedPermissionEvaluatorProxy(realSubject, cache, registry);

        assertThat(proxy.hasPermission(10L, 20L, PermissionBit.VIEW_CHANNEL)).isFalse();
        assertThat(proxy.hasPermission(10L, 20L, PermissionBit.SEND_MESSAGE)).isFalse();

        assertThat(realSubject.maskReads).hasValue(1);
        assertThat(registry.get("workspace.permission.check").timer().count()).isEqualTo(2);
    }

    @Test
    @DisplayName("Sau 1000 lần warm-up, trung bình mỗi lần kiểm tra dưới 2ms")
    void warmCacheChecksAverageBelowTwoMilliseconds() {
        FakePermissionCache cache = new FakePermissionCache();
        cache.put(10L, 20L, PermissionBit.VIEW_CHANNEL.mask());
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        CachedPermissionEvaluatorProxy proxy = new CachedPermissionEvaluatorProxy(
                new FakePermissionEvaluator(PermissionBit.VIEW_CHANNEL.mask()),
                cache,
                registry
        );

        for (int index = 0; index < 1_000; index++) {
            proxy.hasPermission(10L, 20L, PermissionBit.VIEW_CHANNEL);
        }
        long start = System.nanoTime();
        int measuredCalls = 10_000;
        for (int index = 0; index < measuredCalls; index++) {
            proxy.hasPermission(10L, 20L, PermissionBit.VIEW_CHANNEL);
        }
        double averageMillis = (System.nanoTime() - start) / (double) measuredCalls / 1_000_000.0;

        assertThat(averageMillis).isLessThan(2.0);
        assertThat(registry.get("workspace.permission.check").timer().count()).isEqualTo(11_000);
    }

    private static final class FakePermissionEvaluator implements PermissionMaskProvider {
        private final long mask;
        private final AtomicInteger maskReads = new AtomicInteger();

        private FakePermissionEvaluator(long mask) {
            this.mask = mask;
        }

        @Override
        public boolean hasPermission(Long userId, Long channelId, PermissionBit permission) {
            return PermissionCalculator.has(mask, permission);
        }

        @Override
        public long getEffectiveMask(Long userId, Long channelId) {
            maskReads.incrementAndGet();
            return mask;
        }
    }

    private static final class FakePermissionCache implements PermissionCache {
        private final Map<String, Long> masks = new HashMap<>();

        @Override
        public OptionalLong get(Long userId, Long channelId) {
            Long mask = masks.get(key(userId, channelId));
            return mask == null ? OptionalLong.empty() : OptionalLong.of(mask);
        }

        @Override
        public void put(Long userId, Long channelId, long mask) {
            masks.put(key(userId, channelId), mask);
        }

        @Override
        public void invalidateChannel(Long channelId) {
            masks.keySet().removeIf(key -> key.endsWith(":" + channelId));
        }

        @Override
        public void invalidateRoles(Long serverId, java.util.Set<Long> roleIds) {
            masks.clear();
        }

        private static String key(Long userId, Long channelId) {
            return userId + ":" + channelId;
        }
    }
}
