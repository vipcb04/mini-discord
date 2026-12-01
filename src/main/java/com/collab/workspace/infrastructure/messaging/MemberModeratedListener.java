package com.collab.workspace.infrastructure.messaging;

import com.collab.shared.event.CollabEvents.MemberModeratedEvent;
import com.collab.workspace.application.AuditLogService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

import static com.collab.shared.config.RabbitMQConfig.QUEUE_WORKSPACE_AUDIT;

@Component
public class MemberModeratedListener {
    private final AuditLogService auditLog;

    public MemberModeratedListener(AuditLogService auditLog) {
        this.auditLog = auditLog;
    }

    @RabbitListener(queues = QUEUE_WORKSPACE_AUDIT)
    public void onMemberModerated(MemberModeratedEvent event) {
        auditLog.record(
                event.serverId(),
                event.actorId(),
                event.action(),
                event.targetUserId(),
                Map.of("targetUserId", event.targetUserId()),
                event.occurredAt()
        );
    }
}
