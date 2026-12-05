package com.collab.engagement.application;

import com.collab.engagement.application.port.MessageSearchPort;
import com.collab.engagement.domain.MessageSearchSpecification;
import com.collab.messaging.application.port.DmRepositoryPort;
import com.collab.workspace.application.PermissionQueryPort;
import com.collab.shared.kernel.PermissionBit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MessageSearchService {
    private final MessageSearchPort searchPort;
    private final PermissionQueryPort permissionQuery;

    @Autowired(required = false)
    private DmRepositoryPort dmRepository;

    public MessageSearchService(MessageSearchPort searchPort, PermissionQueryPort permissionQuery) {
        this.searchPort = searchPort;
        this.permissionQuery = permissionQuery;
    }

    public List<MessageSearchPort.SearchResult> search(
            Long userId,
            String query,
            Long senderId,
            Long channelId,
            Boolean hasAttachments
    ) {
        boolean isDmParticipant = dmRepository != null
                && dmRepository.findById(channelId).map(dm -> dm.hasParticipant(userId)).orElse(false);
        if (!isDmParticipant && !permissionQuery.hasPermission(userId, channelId, PermissionBit.VIEW_CHANNEL)) {
            throw new AccessDeniedException("Bạn không có quyền tìm kiếm trong kênh này.");
        }
        return searchPort.search(new MessageSearchSpecification(query, senderId, channelId, hasAttachments), 50);
    }
}
