package com.collab.workspace.api;

import com.collab.workspace.application.CreateCategoryUseCase;
import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.application.ManageCategoryUseCase;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CategoryController {
    private final CreateCategoryUseCase createCategory;
    private final ManageCategoryUseCase manageCategory;

    public CategoryController(
            CreateCategoryUseCase createCategory,
            ManageCategoryUseCase manageCategory
    ) {
        this.createCategory = createCategory;
        this.manageCategory = manageCategory;
    }

    @PostMapping("/api/servers/{serverId}/categories")
    public CategoryResponse create(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long serverId,
            @Valid @RequestBody CreateCategoryRequest request
    ) {
        CategoryData category = createCategory.execute(
                currentUser.userId(),
                serverId,
                request.name(),
                request.position(),
                request.syncDefault(),
                new PermissionOverwrite(valueOrZero(request.allowMask()), valueOrZero(request.denyMask()))
        );
        return CategoryResponse.from(category);
    }

    @PutMapping("/api/categories/{categoryId}")
    public CategoryResponse rename(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long categoryId,
            @Valid @RequestBody UpdateCategoryRequest request
    ) {
        CategoryData updated = manageCategory.rename(currentUser.userId(), categoryId, request.name());
        return CategoryResponse.from(updated);
    }

    @DeleteMapping("/api/categories/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long categoryId
    ) {
        manageCategory.delete(currentUser.userId(), categoryId);
    }

    private static long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }

    public record CreateCategoryRequest(
            @NotBlank @Size(max = 100) String name,
            @Min(0) int position,
            Boolean syncDefault,
            Long allowMask,
            Long denyMask
    ) {
        public CreateCategoryRequest {
            syncDefault = syncDefault == null || syncDefault;
        }
    }

    public record UpdateCategoryRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record CategoryResponse(
            Long id,
            Long serverId,
            String name,
            int position,
            boolean syncDefault
    ) {
        private static CategoryResponse from(CategoryData category) {
            return new CategoryResponse(
                    category.id(),
                    category.serverId(),
                    category.name(),
                    category.position(),
                    category.syncDefault()
            );
        }
    }
}
