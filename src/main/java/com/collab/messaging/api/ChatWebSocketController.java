package com.collab.messaging.api;

import com.collab.messaging.application.MessageCommandService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.security.Principal;

/**
 * STOMP WebSocket controller allowing clients to send messages directly over `/app/channels/{channelId}/send`.
 */
@Controller
public class ChatWebSocketController {

    private final MessageCommandService commandService;

    public ChatWebSocketController(MessageCommandService commandService) {
        this.commandService = commandService;
    }

    @MessageMapping("/channels/{channelId}/send")
    public void sendViaWebSocket(
            @DestinationVariable Long channelId,
            @Payload MessageDtos.SendMessageRequest request,
            Principal principal
    ) {
        if (principal == null || principal.getName() == null || request == null) {
            return;
        }
        Long userId = Long.parseLong(principal.getName());
        commandService.sendOrExecuteCommand(
                channelId, userId, request.content(), request.attachmentIds());
    }
}
