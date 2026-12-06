package com.collab.messaging.application.port;

import java.util.List;

/**
 * Outbound port for ephemeral WebRTC Voice Channel participant state stored in Redis
 * so all horizontally scaled nodes (app-1, app-2) share the exact same voice room state.
 */
public interface VoiceRoomStatePort {

    List<VoiceParticipant> join(Long channelId, Long userId, String displayName);

    List<VoiceParticipant> leave(Long channelId, Long userId);

    List<VoiceParticipant> updateAudioState(Long channelId, Long userId, boolean muted, boolean deafened);

    List<VoiceParticipant> getParticipants(Long channelId);

    record VoiceParticipant(
            String userId,
            String displayName,
            boolean muted,
            boolean deafened
    ) {}
}
