package com.collab.engagement.api;

import com.collab.engagement.application.IncomingWebhookService;
import com.collab.shared.kernel.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class IncomingWebhookController {
    private final IncomingWebhookService webhookService;

    public IncomingWebhookController(IncomingWebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/api/webhooks/{token}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<Void> receive(
            @PathVariable String token,
            @RequestHeader(name = "X-GitHub-Event", required = false) String eventName,
            @RequestBody Map<String, Object> payload
    ) {
        webhookService.receive(token, eventName, payload);
        return ApiResponse.ok("Webhook đã được chuyển đến kênh chat.", null);
    }
}
