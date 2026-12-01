package com.collab.engagement.domain;

public enum PresenceStatus implements UserPresenceState {
    ONLINE(true, false),
    IDLE(true, false),
    DO_NOT_DISTURB(false, false),
    OFFLINE(false, true);

    private final boolean realtimeToast;
    private final boolean emailFallback;

    PresenceStatus(boolean realtimeToast, boolean emailFallback) {
        this.realtimeToast = realtimeToast;
        this.emailFallback = emailFallback;
    }

    @Override
    public String statusName() {
        return name();
    }

    @Override
    public boolean allowsRealtimeToast() {
        return realtimeToast;
    }

    @Override
    public boolean requiresEmailFallback() {
        return emailFallback;
    }
}
