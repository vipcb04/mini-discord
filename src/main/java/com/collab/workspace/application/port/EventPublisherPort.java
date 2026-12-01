package com.collab.workspace.application.port;

import com.collab.shared.kernel.DomainEvent;

public interface EventPublisherPort {
    void publish(DomainEvent event);
}
