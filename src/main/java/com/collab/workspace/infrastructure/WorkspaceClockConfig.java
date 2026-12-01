package com.collab.workspace.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class WorkspaceClockConfig {
    @Bean
    public Clock workspaceClock() {
        return Clock.systemUTC();
    }
}
