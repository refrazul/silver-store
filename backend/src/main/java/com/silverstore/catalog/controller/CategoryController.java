package com.silverstore.catalog.controller;

import com.silverstore.catalog.dto.CategoryDtos.CategoryRequest;
import com.silverstore.catalog.dto.CategoryDtos.CategoryResponse;
import com.silverstore.catalog.service.CategoryService;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.store.service.StoreContext;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CategoryController {

    private final CategoryService service;
    private final StoreContext storeContext;

    public CategoryController(CategoryService service, StoreContext storeContext) {
        this.service = service;
        this.storeContext = storeContext;
    }

    @GetMapping("/categories")
    public List<CategoryResponse> publicList() {
        return service.listActive(storeContext.publicStoreId());
    }

    @GetMapping("/categories/{slug}")
    public CategoryResponse publicGet(@PathVariable String slug) {
        return service.getActiveBySlug(storeContext.publicStoreId(), slug);
    }

    @GetMapping("/admin/categories")
    @PreAuthorize("hasAuthority('CATALOG_READ')")
    public List<CategoryResponse> adminList(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.listAll(user.storeId());
    }

    @PostMapping("/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CATEGORY_WRITE')")
    public CategoryResponse create(@AuthenticationPrincipal AuthenticatedUser user,
                                   @Valid @RequestBody CategoryRequest req) {
        return service.create(user, req);
    }

    @PutMapping("/admin/categories/{id}")
    @PreAuthorize("hasAuthority('CATEGORY_WRITE')")
    public CategoryResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                   @Valid @RequestBody CategoryRequest req) {
        return service.update(user, id, req);
    }

    @DeleteMapping("/admin/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('CATEGORY_WRITE')")
    public void delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        service.delete(user, id);
    }
}
