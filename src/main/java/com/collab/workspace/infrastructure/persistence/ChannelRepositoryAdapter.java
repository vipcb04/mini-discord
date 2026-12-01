package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.application.port.ChannelRepositoryPort;
import com.collab.workspace.domain.channel.ChannelData;
import com.collab.workspace.domain.channel.ChannelType;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ChannelRepositoryAdapter implements ChannelRepositoryPort {
    private final SpringDataChannelRepository repository;

    public ChannelRepositoryAdapter(SpringDataChannelRepository repository) {
        this.repository = repository;
    }

    @Override
    public ChannelData save(ChannelData channel) {
        WorkspaceChannelEntity saved = repository.save(toEntity(channel));
        return toDomain(saved);
    }

    @Override
    public Optional<ChannelData> findById(Long channelId) {
        return repository.findById(channelId).map(ChannelRepositoryAdapter::toDomain);
    }

    @Override
    public List<ChannelData> findByServerId(Long serverId) {
        return repository.findAllByServerIdOrderByPositionAsc(serverId).stream()
                .map(ChannelRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public void deleteById(Long channelId) {
        repository.deleteById(channelId);
    }

    private static WorkspaceChannelEntity toEntity(ChannelData channel) {
        return new WorkspaceChannelEntity(
                channel.id(),
                channel.serverId(),
                channel.categoryId(),
                channel.name(),
                channel.type().name(),
                channel.position(),
                channel.syncPermissions(),
                channel.slowmodeSeconds(),
                channel.overwrite().allow(),
                channel.overwrite().deny()
        );
    }

    private static ChannelData toDomain(WorkspaceChannelEntity entity) {
        return new ChannelData(
                entity.getId(),
                entity.getServerId(),
                entity.getCategoryId(),
                entity.getName(),
                ChannelType.valueOf(entity.getType()),
                entity.getPosition(),
                entity.isSyncPermissions(),
                entity.getSlowmodeSeconds(),
                new PermissionOverwrite(entity.getAllowMask(), entity.getDenyMask())
        );
    }
}
