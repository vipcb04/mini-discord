package com.collab.messaging.api;

import com.collab.messaging.application.VoiceSignalingService;
import com.collab.messaging.application.port.VoiceRoomStatePort;
import com.collab.shared.kernel.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/channels/{channelId}/voice")
public class VoiceController {

    private final VoiceSignalingService voiceSignalingService;

    public VoiceController(VoiceSignalingService voiceSignalingService) {
        this.voiceSignalingService = voiceSignalingService;
    }

    @GetMapping("/participants")
    public ApiResponse<List<VoiceRoomStatePort.VoiceParticipant>> participants(
            @PathVariable Long channelId,
            Principal principal
    ) {
        return ApiResponse.ok(voiceSignalingService.getParticipants(channelId, currentUserId(principal)));
    }

    @PostMapping("/join")
    public ApiResponse<List<VoiceRoomStatePort.VoiceParticipant>> join(
            @PathVariable Long channelId,
            @RequestBody(required = false) JoinVoiceRequest request,
            Principal principal
    ) {
        String displayName = request != null ? request.displayName() : null;
        return ApiResponse.ok(voiceSignalingService.join(channelId, currentUserId(principal), displayName));
    }

    @PostMapping("/leave")
    public ApiResponse<List<VoiceRoomStatePort.VoiceParticipant>> leave(
            @PathVariable Long channelId,
            Principal principal
    ) {
        return ApiResponse.ok(voiceSignalingService.leave(channelId, currentUserId(principal)));
    }

    @PostMapping("/audio-state")
    public ApiResponse<List<VoiceRoomStatePort.VoiceParticipant>> audioState(
            @PathVariable Long channelId,
            @RequestBody AudioStateRequest request,
            Principal principal
    ) {
        return ApiResponse.ok(voiceSignalingService.updateAudioState(
                channelId,
                currentUserId(principal),
                request.muted(),
                request.deafened()
        ));
    }

    @PostMapping("/signal")
    public ApiResponse<Void> signal(
            @PathVariable Long channelId,
            @RequestBody SignalRequest request,
            Principal principal
    ) {
        voiceSignalingService.relaySignal(
                channelId,
                currentUserId(principal),
                request.targetUserId(),
                request.signalType(),
                request.data()
        );
        return ApiResponse.ok(null);
    }

    private Long currentUserId(Principal principal) {
        return Long.parseLong(principal.getName());
    }

    public record JoinVoiceRequest(String displayName) {}

    public record AudioStateRequest(boolean muted, boolean deafened) {}

    public record SignalRequest(String targetUserId, String signalType, Object data) {}
}
