package com.collab.workspace.api;

import com.collab.workspace.application.CreateCategoryUseCase;
import com.collab.workspace.application.CurrentUser;
import com.collab.workspace.domain.channel.CategoryData;
import com.collab.workspace.domain.permission.PermissionOverwrite;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/servers/{serverId}/categories")
public class CategoryController {
    private final CreateCategoryUseCase createCategory;

    public CategoryController(CreateCategoryUseCase createCategory) {
        this.createCategory = createCategory;
    }

    @PostMapping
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
        return new CategoryResponse(
                category.id(),
                category.serverId(),
                category.name(),
                category.position(),
                category.syncDefault()
        );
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

    public record CategoryResponse(
            Long id,
            Long serverId,
            String name,
            int position,
            boolean syncDefault
    ) {
    }
}
