package com.collab.messaging.domain.command;

import java.util.Optional;

/**
 * Domain-level receiver port used by concrete SlashCommand implementations
 * so domain commands stay completely independent of Spring/Redis/JPA.
 */
public interface SlashCommandGateway {
    boolean canManageMessages(Long userId, Long channelId);

    int deleteLatestMessages(Long channelId, int count);

    int getSlowmodeSeconds(Long channelId);

    void setSlowmodeSeconds(Long channelId, int seconds);

    default Optional<Integer> getPreviousSlowmodeSeconds(Long channelId) {
        return Optional.empty();
    }

    default void savePreviousSlowmodeSeconds(Long channelId, int seconds) {
    }

    void muteUser(Long channelId, Long targetUserId, long durationSeconds);

    void unmuteUser(Long channelId, Long targetUserId);
}
