package com.collab.workspace.infrastructure.persistence;

import com.collab.workspace.application.port.CategoryRepositoryPort;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class CategoryRepositoryAdapter implements CategoryRepositoryPort {
    private final SpringDataCategoryRepository repository;

    public CategoryRepositoryAdapter(SpringDataCategoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public CategoryData save(CategoryData category) {
        WorkspaceCategoryEntity saved = repository.save(toEntity(category));
        return toDomain(saved);
    }

    @Override
    public Optional<CategoryData> findById(Long categoryId) {
        return repository.findById(categoryId).map(CategoryRepositoryAdapter::toDomain);
    }

    @Override
    public List<CategoryData> findByServerId(Long serverId) {
        return repository.findAllByServerIdOrderByPositionAsc(serverId).stream()
                .map(CategoryRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public void deleteById(Long categoryId) {
        repository.deleteById(categoryId);
    }

    private static WorkspaceCategoryEntity toEntity(CategoryData category) {
        return new WorkspaceCategoryEntity(
                category.id(),
                category.serverId(),
                category.name(),
                category.position(),
                category.syncDefault(),
                category.overwrite().allow(),
                category.overwrite().deny()
        );
    }

    private static CategoryData toDomain(WorkspaceCategoryEntity entity) {
        return new CategoryData(
                entity.getId(),
                entity.getServerId(),
                entity.getName(),
                entity.getPosition(),
                entity.isSyncDefault(),
                new PermissionOverwrite(entity.getAllowMask(), entity.getDenyMask())
        );
    }
}
