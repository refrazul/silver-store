package com.silverstore.catalog.service;

import com.silverstore.audit.service.AuditService;
import com.silverstore.catalog.dto.CategoryDtos.CategoryRequest;
import com.silverstore.catalog.dto.CategoryDtos.CategoryResponse;
import com.silverstore.catalog.entity.Category;
import com.silverstore.catalog.repository.CategoryRepository;
import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.common.util.Slugs;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final AuditService audit;

    public CategoryService(CategoryRepository categories, AuditService audit) {
        this.categories = categories;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listActive(Long storeId) {
        return categories.findAllByStoreIdAndActiveTrueOrderByNameAsc(storeId).stream()
                .map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAll(Long storeId) {
        return categories.findAllByStoreIdOrderByNameAsc(storeId).stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getActiveBySlug(Long storeId, String slug) {
        return categories.findByStoreIdAndSlug(storeId, slug).filter(Category::isActive)
                .map(CategoryResponse::from)
                .orElseThrow(() -> new NotFoundException("Categoría", slug));
    }

    public Category require(Long storeId, Long id) {
        return categories.findByIdAndStoreId(id, storeId).orElseThrow(() -> new NotFoundException("Categoría", id));
    }

    @Transactional
    public CategoryResponse create(AuthenticatedUser actor, CategoryRequest req) {
        String slug = slugFor(req);
        if (categories.existsByStoreIdAndSlug(actor.storeId(), slug)) {
            throw new BusinessException("SLUG_TAKEN", "Ya existe una categoría con el slug '" + slug + "'");
        }
        Category c = new Category(actor.storeId(), req.name().trim(), slug);
        apply(actor, c, req);
        categories.save(c);
        audit.record(actor, "CATEGORY_CREATED", "CATEGORY", c.getId(), Map.of("name", c.getName()));
        return CategoryResponse.from(c);
    }

    @Transactional
    public CategoryResponse update(AuthenticatedUser actor, Long id, CategoryRequest req) {
        Category c = require(actor.storeId(), id);
        String slug = slugFor(req);
        if (!slug.equals(c.getSlug()) && categories.existsByStoreIdAndSlug(actor.storeId(), slug)) {
            throw new BusinessException("SLUG_TAKEN", "Ya existe una categoría con el slug '" + slug + "'");
        }
        if (id.equals(req.parentId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PARENT", "Una categoría no puede ser su propia madre");
        }
        c.setName(req.name().trim());
        c.setSlug(slug);
        apply(actor, c, req);
        audit.record(actor, "CATEGORY_UPDATED", "CATEGORY", c.getId(), Map.of("name", c.getName(), "active", c.isActive()));
        return CategoryResponse.from(c);
    }

    @Transactional
    public void delete(AuthenticatedUser actor, Long id) {
        Category c = require(actor.storeId(), id);
        if (categories.countProducts(id) > 0 || categories.existsByStoreIdAndParentId(actor.storeId(), id)) {
            throw new BusinessException("CATEGORY_IN_USE",
                    "La categoría tiene productos o subcategorías. Desactívala en lugar de eliminarla.");
        }
        categories.delete(c);
        audit.record(actor, "CATEGORY_DELETED", "CATEGORY", id, Map.of("name", c.getName()));
    }

    private void apply(AuthenticatedUser actor, Category c, CategoryRequest req) {
        if (req.parentId() != null) require(actor.storeId(), req.parentId());
        c.setParentId(req.parentId());
        c.setDescription(blankToNull(req.description()));
        c.setImageUrl(blankToNull(req.imageUrl()));
        c.setActive(req.active());
    }

    private static String slugFor(CategoryRequest req) {
        String slug = req.slug() == null || req.slug().isBlank() ? Slugs.slugify(req.name()) : req.slug();
        if (slug.isBlank()) throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_SLUG", "Nombre inválido");
        return slug;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
