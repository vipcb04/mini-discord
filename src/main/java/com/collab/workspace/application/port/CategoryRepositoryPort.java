package com.collab.workspace.application.port;

import com.collab.workspace.domain.channel.CategoryData;

import java.util.List;
import java.util.Optional;

public interface CategoryRepositoryPort {
    CategoryData save(CategoryData category);

    Optional<CategoryData> findById(Long categoryId);

    List<CategoryData> findByServerId(Long serverId);

    default void deleteById(Long categoryId) {
        throw new UnsupportedOperationException("deleteById not implemented");
    }
}
