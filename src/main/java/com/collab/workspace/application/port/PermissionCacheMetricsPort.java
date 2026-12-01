package com.collab.workspace.application.port;

public interface PermissionCacheMetricsPort {
    CacheSnapshot snapshot();

    record CacheSnapshot(long hits, long misses) {
    }
}
