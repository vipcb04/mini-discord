package com.collab.messaging.application;

import com.collab.messaging.application.port.DmRepositoryPort;
import com.collab.messaging.domain.MessagingDomainException;
import com.collab.shared.kernel.SnowflakeIdGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class DmService {

    private final DmRepositoryPort dmRepository;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public DmService(DmRepositoryPort dmRepository, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.dmRepository = dmRepository;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Transactional
    public DmRepositoryPort.DmConversation openOrCreateDm(Long currentUserId, Long targetUserId) {
        if (targetUserId == null || currentUserId.equals(targetUserId)) {
            throw new MessagingDomainException("INVALID_DM_TARGET", "Không thể tạo cuộc trò chuyện riêng với chính mình.");
        }
        return dmRepository.findOrCreate(snowflakeIdGenerator.nextId(), currentUserId, targetUserId, Instant.now());
    }

    @Transactional(readOnly = true)
    public List<DmRepositoryPort.DmConversation> listMyDms(Long currentUserId) {
        return dmRepository.findByParticipant(currentUserId);
    }

    @Transactional(readOnly = true)
    public boolean isDmChannel(Long channelId) {
        return dmRepository.findById(channelId).isPresent();
    }

    @Transactional(readOnly = true)
    public boolean isDmParticipant(Long channelId, Long userId) {
        return dmRepository.findById(channelId)
                .map(dm -> dm.hasParticipant(userId))
                .orElse(false);
    }
}
