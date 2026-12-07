package com.silverstore.catalog.dto;

import com.silverstore.catalog.entity.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class CategoryDtos {
    private CategoryDtos() {}

    public record CategoryResponse(Long id, Long parentId, String name, String slug, String description,
                                   String imageUrl, boolean active) {
        public static CategoryResponse from(Category c) {
            return new CategoryResponse(c.getId(), c.getParentId(), c.getName(), c.getSlug(), c.getDescription(),
                    c.getImageUrl(), c.isActive());
        }
    }

    public record CategoryRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 140) @Pattern(regexp = "^$|^[a-z0-9]+(-[a-z0-9]+)*$", message = "slug inválido") String slug,
            @Size(max = 2000) String description,
            @Size(max = 500) String imageUrl,
            Long parentId,
            boolean active) {}
}
