package com.collab.workspace.api;

import com.collab.workspace.application.DemoPermissionBenchmarkUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("demo")
@RequestMapping("/api/demo")
public class DemoController {
    private final DemoPermissionBenchmarkUseCase permissionBenchmark;

    public DemoController(DemoPermissionBenchmarkUseCase permissionBenchmark) {
        this.permissionBenchmark = permissionBenchmark;
    }

    @GetMapping("/permission-benchmark")
    public PermissionBenchmarkResponse benchmarkPermissions() {
        DemoPermissionBenchmarkUseCase.BenchmarkResult result = permissionBenchmark.execute();
        return new PermissionBenchmarkResponse(
                result.iterations(),
                result.averageMicros(),
                result.p95Micros(),
                result.cacheHitRatio()
        );
    }

    public record PermissionBenchmarkResponse(
            int iterations,
            double averageMicros,
            double p95Micros,
            double cacheHitRatio
    ) {
    }
}
