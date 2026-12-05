package com.collab.messaging.application.port;

/**
 * Outbound port for ephemeral moderation state stored in Redis (Slowmode cooldown, Channel slowmode override, User mutes).
 */
public interface ModerationStatePort {

    boolean isUserMuted(Long channelId, Long userId);

    void muteUser(Long channelId, Long userId, long durationSeconds);

    void unmuteUser(Long channelId, Long userId);

    Integer getChannelSlowmodeOverride(Long channelId);

    void setChannelSlowmodeOverride(Long channelId, int seconds);

    default Integer getPreviousChannelSlowmode(Long channelId) {
        return null;
    }

    default void setPreviousChannelSlowmode(Long channelId, int seconds) {
    }

    /**
     * Checks remaining cooldown for user in channel; if 0 and slowmodeSeconds > 0, records the cooldown window.
     */
    long checkAndRecordSlowmode(Long channelId, Long userId, int effectiveSlowmodeSeconds);
}
