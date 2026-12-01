package com.collab.workspace.infrastructure.permission;

import com.collab.shared.kernel.PermissionBit;
import com.collab.workspace.application.PermissionEvaluator;
import com.collab.workspace.application.PermissionQueryPort;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
@Primary
public class PermissionQueryPortAdapter implements PermissionQueryPort {
    private final PermissionEvaluator evaluator;

    public PermissionQueryPortAdapter(PermissionEvaluator evaluator) {
        this.evaluator = Objects.requireNonNull(evaluator);
    }

    @Override
    public boolean hasPermission(Long userId, Long channelId, PermissionBit permission) {
        return evaluator.hasPermission(
                userId,
                channelId,
                com.collab.workspace.domain.permission.PermissionBit.valueOf(permission.name())
        );
    }
}
