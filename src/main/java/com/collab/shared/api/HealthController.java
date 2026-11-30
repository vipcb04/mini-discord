package com.collab.shared.api;

import com.collab.shared.kernel.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Exposes current node ID (app-1 / app-2) to visually verify Nginx Load Balancing & Failover.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final String instanceId;

    public HealthController(@Value("${app.instance-id:local-node}") String instanceId) {
        this.instanceId = instanceId;
    }

    @GetMapping
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.ok(Map.of(
                "status", "UP",
                "instanceId", instanceId
        ));
    }
}
