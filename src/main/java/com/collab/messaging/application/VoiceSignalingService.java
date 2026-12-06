package com.collab.messaging.application;

import com.collab.messaging.application.port.DmRepositoryPort;
import com.collab.messaging.application.port.RealtimeBroadcastPort;
import com.collab.messaging.application.port.VoiceRoomStatePort;
import com.collab.messaging.domain.MessagingDomainException;
import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.PermissionQueryPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * WebRTC Signaling & Voice Room coordinator over the existing Redis Pub/Sub Backplane.
 * Supports Level-1 WebRTC P2P Mesh across multiple horizontally scaled app nodes.
 */
@Service
public class VoiceSignalingService {

    private final VoiceRoomStatePort voiceRoomState;
    private final RealtimeBroadcastPort realtimeBroadcast;
    private final PermissionQueryPort permissionQuery;
    private DmRepositoryPort dmRepository;

    public VoiceSignalingService(
            VoiceRoomStatePort voiceRoomState,
            RealtimeBroadcastPort realtimeBroadcast,
            PermissionQueryPort permissionQuery
    ) {
        this.voiceRoomState = voiceRoomState;
        this.realtimeBroadcast = realtimeBroadcast;
        this.permissionQuery = permissionQuery;
    }

    @Autowired(required = false)
    public void setDmRepository(DmRepositoryPort dmRepository) {
        this.dmRepository = dmRepository;
    }

    public List<VoiceRoomStatePort.VoiceParticipant> getParticipants(Long channelId, Long userId) {
        requireAccess(channelId, userId);
        return voiceRoomState.getParticipants(channelId);
    }

    public List<VoiceRoomStatePort.VoiceParticipant> join(Long channelId, Long userId, String displayName) {
        requireAccess(channelId, userId);
        List<VoiceRoomStatePort.VoiceParticipant> participants = voiceRoomState.join(channelId, userId, displayName);
        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "VOICE_PEER_JOINED",
                channelId,
                Map.of(
                        "channelId", channelId.toString(),
                        "userId", userId.toString(),
                        "displayName", displayName == null || displayName.isBlank() ? "User #" + userId : displayName.trim(),
                        "participants", toParticipantMaps(participants)
                )
        ));
        return participants;
    }

    public List<VoiceRoomStatePort.VoiceParticipant> leave(Long channelId, Long userId) {
        List<VoiceRoomStatePort.VoiceParticipant> participants = voiceRoomState.leave(channelId, userId);
        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "VOICE_PEER_LEFT",
                channelId,
                Map.of(
                        "channelId", channelId.toString(),
                        "userId", userId.toString(),
                        "participants", toParticipantMaps(participants)
                )
        ));
        return participants;
    }

    public List<VoiceRoomStatePort.VoiceParticipant> updateAudioState(
            Long channelId,
            Long userId,
            boolean muted,
            boolean deafened
    ) {
        requireAccess(channelId, userId);
        List<VoiceRoomStatePort.VoiceParticipant> participants =
                voiceRoomState.updateAudioState(channelId, userId, muted, deafened);
        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "VOICE_PARTICIPANTS_UPDATED",
                channelId,
                Map.of(
                        "channelId", channelId.toString(),
                        "participants", toParticipantMaps(participants)
                )
        ));
        return participants;
    }

    public void relaySignal(
            Long channelId,
            Long fromUserId,
            String targetUserId,
            String signalType,
            Object data
    ) {
        requireAccess(channelId, fromUserId);
        if (targetUserId == null || targetUserId.isBlank() || signalType == null || signalType.isBlank()) {
            throw new MessagingDomainException("INVALID_SIGNAL", "Thiếu thông tin đích hoặc loại tín hiệu WebRTC.");
        }
        realtimeBroadcast.broadcastToChannel(channelId, new RealtimeBroadcastPort.RealtimePacket(
                "VOICE_SIGNAL",
                channelId,
                Map.of(
                        "channelId", channelId.toString(),
                        "fromUserId", fromUserId.toString(),
                        "targetUserId", targetUserId,
                        "signalType", signalType,
                        "data", data == null ? Map.of() : data
                )
        ));
    }

    private void requireAccess(Long channelId, Long userId) {
        boolean isDm = dmRepository != null
                && dmRepository.findById(channelId).map(dm -> dm.hasParticipant(userId)).orElse(false);
        if (!isDm && !permissionQuery.hasPermission(userId, channelId, PermissionBit.VIEW_CHANNEL)) {
            throw new MessagingDomainException("FORBIDDEN", "Bạn không có quyền truy cập kênh thoại này.");
        }
    }

    private List<Map<String, Object>> toParticipantMaps(List<VoiceRoomStatePort.VoiceParticipant> list) {
        return list.stream()
                .map(p -> Map.<String, Object>of(
                        "userId", p.userId(),
                        "displayName", p.displayName(),
                        "muted", p.muted(),
                        "deafened", p.deafened()
                ))
                .toList();
    }
}
