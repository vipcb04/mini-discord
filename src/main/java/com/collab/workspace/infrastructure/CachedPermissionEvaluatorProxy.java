package com.collab.workspace.infrastructure;

import com.collab.workspace.application.PermissionEvaluator;
import com.collab.workspace.application.PermissionMaskProvider;
import com.collab.workspace.application.port.PermissionCache;
import com.collab.workspace.application.port.PermissionCacheMetricsPort;
import com.collab.workspace.domain.permission.PermissionBit;
import com.collab.workspace.domain.permission.PermissionCalculator;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.OptionalLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * Pattern: PROXY (Caching Proxy) | Role: Proxy | Why: Reuses permission masks from Redis to avoid repeated repository reads.
 */
@Component
@Primary
public class CachedPermissionEvaluatorProxy implements PermissionEvaluator, PermissionCacheMetricsPort {
    private final PermissionMaskProvider realSubject;
    private final PermissionCache permissionCache;
    private final Timer checkTimer;
    private final LongAdder cacheHits = new LongAdder();
    private final LongAdder cacheMisses = new LongAdder();

    public CachedPermissionEvaluatorProxy(
            @Qualifier("dbPermissionEvaluator")
            PermissionMaskProvider realSubject,
            PermissionCache permissionCache,
            MeterRegistry meterRegistry
    ) {
        this.realSubject = Objects.requireNonNull(realSubject);
        this.permissionCache = Objects.requireNonNull(permissionCache);
        this.checkTimer = Timer.builder("workspace.permission.check").register(meterRegistry);
    }

    @Override
    public boolean hasPermission(Long userId, Long channelId, PermissionBit permission) {
        return checkTimer.record(() ->
                PermissionCalculator.has(getEffectiveMask(userId, channelId), permission)
        );
    }

    public long getEffectiveMask(Long userId, Long channelId) {
        OptionalLong cachedMask = permissionCache.get(userId, channelId);
        if (cachedMask.isPresent()) {
            cacheHits.increment();
            return cachedMask.getAsLong();
        }

        cacheMisses.increment();
        long computedMask = realSubject.getEffectiveMask(userId, channelId);
        permissionCache.put(userId, channelId, computedMask);
        return computedMask;
    }

    @Override
    public CacheSnapshot snapshot() {
        return new CacheSnapshot(cacheHits.sum(), cacheMisses.sum());
    }
}
