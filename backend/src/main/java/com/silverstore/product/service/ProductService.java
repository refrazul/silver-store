package com.silverstore.product.service;

import com.silverstore.audit.service.AuditService;
import com.silverstore.catalog.entity.Category;
import com.silverstore.catalog.service.CategoryService;
import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.common.util.Slugs;
import com.silverstore.common.web.PageResponse;
import com.silverstore.common.web.Pages;
import com.silverstore.inventory.dto.InventoryDtos.StockLevel;
import com.silverstore.inventory.service.InventoryService;
import com.silverstore.media.storage.MediaStorage;
import com.silverstore.product.dto.ProductDtos.ProductDetailResponse;
import com.silverstore.product.dto.ProductDtos.ProductRequest;
import com.silverstore.product.dto.ProductDtos.ProductSummaryResponse;
import com.silverstore.product.dto.ProductDtos.VariantRequest;
import com.silverstore.product.entity.Product;
import com.silverstore.product.entity.ProductImage;
import com.silverstore.product.entity.ProductVariant;
import com.silverstore.product.repository.ProductImageRepository;
import com.silverstore.product.repository.ProductRepository;
import com.silverstore.product.repository.ProductVariantRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ProductService {

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final ProductImageRepository images;
    private final CategoryService categories;
    private final VariantService variantService;
    private final InventoryService inventory;
    private final MediaStorage mediaStorage;
    private final ProductMapper mapper;
    private final AuditService audit;

    public ProductService(ProductRepository products, ProductVariantRepository variants, ProductImageRepository images,
                          CategoryService categories, VariantService variantService, InventoryService inventory,
                          MediaStorage mediaStorage, ProductMapper mapper, AuditService audit) {
        this.products = products;
        this.variants = variants;
        this.images = images;
        this.categories = categories;
        this.variantService = variantService;
        this.inventory = inventory;
        this.mediaStorage = mediaStorage;
        this.mapper = mapper;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> search(Long storeId, String q, Long categoryId, Boolean active,
                                                       int page, int size) {
        Page<Product> result = products.adminSearch(storeId, Pages.likePattern(q), categoryId, active,
                Pages.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        List<Long> ids = result.getContent().stream().map(Product::getId).toList();
        Map<Long, List<ProductVariant>> variantsByProduct = ids.isEmpty() ? Map.of()
                : variants.findByProducts(storeId, ids).stream()
                        .collect(Collectors.groupingBy(v -> v.getProduct().getId()));
        Map<Long, StockLevel> stock = inventory.stockLevels(storeId,
                variantsByProduct.values().stream().flatMap(List::stream).map(ProductVariant::getId).toList());
        Map<Long, String> imageByProduct = new LinkedHashMap<>();
        if (!ids.isEmpty()) {
            for (ProductImage i : images.findForProducts(storeId, ids)) {
                imageByProduct.putIfAbsent(i.getProductId(), i.getImageUrl());
            }
        }
        return PageResponse.of(result, p -> {
            List<ProductVariant> vs = variantsByProduct.getOrDefault(p.getId(), List.of());
            int onHand = vs.stream().mapToInt(v -> stock.getOrDefault(v.getId(), StockLevel.EMPTY).onHand()).sum();
            int available = vs.stream().mapToInt(v -> stock.getOrDefault(v.getId(), StockLevel.EMPTY).available()).sum();
            return new ProductSummaryResponse(p.getId(), p.getSku(), p.getName(), p.getSlug(), p.getCategory().getId(),
                    p.getCategory().getName(), p.getBasePrice(), p.isActive(), p.isFeatured(), vs.size(), onHand,
                    available, imageByProduct.get(p.getId()));
        });
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse get(Long storeId, Long id) {
        return mapper.detail(require(storeId, id));
    }

    @Transactional
    public ProductDetailResponse create(AuthenticatedUser actor, ProductRequest req) {
        String sku = normalizeSku(req.sku());
        if (products.existsByStoreIdAndSku(actor.storeId(), sku)) {
            throw new BusinessException("SKU_TAKEN", "Ya existe un producto con el SKU " + sku);
        }
        Category category = categories.require(actor.storeId(), req.categoryId());
        String slug = uniqueSlug(actor.storeId(), req.slug(), req.name(), null);
        Product p = new Product(actor.storeId(), category, sku, req.name().trim(), slug, req.basePrice());
        apply(p, req);
        products.save(p);
        audit.record(actor, "PRODUCT_CREATED", "PRODUCT", p.getId(), Map.of("sku", sku, "name", p.getName()));

        if (req.defaultVariant() != null) {
            variantService.create(actor, p.getId(), new VariantRequest(sku, "Única", null, null, null, null, true,
                    req.defaultVariant().initialStock()));
        }
        return mapper.detail(p);
    }

    @Transactional
    public ProductDetailResponse update(AuthenticatedUser actor, Long id, ProductRequest req) {
        Product p = require(actor.storeId(), id);
        String sku = normalizeSku(req.sku());
        if (!sku.equals(p.getSku()) && products.existsByStoreIdAndSku(actor.storeId(), sku)) {
            throw new BusinessException("SKU_TAKEN", "Ya existe un producto con el SKU " + sku);
        }
        if (!req.categoryId().equals(p.getCategory().getId())) {
            p.setCategory(categories.require(actor.storeId(), req.categoryId()));
        }
        p.setSku(sku);
        p.setName(req.name().trim());
        p.setSlug(uniqueSlug(actor.storeId(), req.slug(), req.name(), p));
        apply(p, req);
        audit.record(actor, "PRODUCT_UPDATED", "PRODUCT", p.getId(),
                Map.of("sku", sku, "active", p.isActive(), "basePrice", p.getBasePrice()));
        return mapper.detail(p);
    }

    /** Elimina sólo productos sin historial; los demás deben desactivarse. */
    @Transactional
    public void delete(AuthenticatedUser actor, Long id) {
        Product p = require(actor.storeId(), id);
        List<ProductVariant> vs = variants.findByProductIdOrderByIdAsc(id);
        for (ProductVariant v : vs) {
            if (inventory.hasMovements(v.getId()) || variants.isReferencedByOrders(v.getId())) {
                throw new BusinessException("PRODUCT_HAS_HISTORY",
                        "El producto tiene movimientos o pedidos. Desactívalo en lugar de eliminarlo.");
            }
        }
        for (ProductVariant v : vs) {
            inventory.deleteStockRecord(actor.storeId(), v.getId());
            variants.delete(v);
        }
        List<ProductImage> imgs = images.findByProductIdOrderByPositionAscIdAsc(id);
        images.deleteAll(imgs);
        products.delete(p);
        audit.record(actor, "PRODUCT_DELETED", "PRODUCT", id, Map.of("sku", p.getSku()));
        deleteFilesAfterCommit(imgs);
    }

    public Product require(Long storeId, Long id) {
        return products.findByIdAndStoreId(id, storeId).orElseThrow(() -> new NotFoundException("Producto", id));
    }

    private void apply(Product p, ProductRequest req) {
        p.setDescription(blankToNull(req.description()));
        p.setMaterial(blankToNull(req.material()));
        p.setFinish(blankToNull(req.finish()));
        p.setSupplier(blankToNull(req.supplier()));
        p.setWeightGrams(req.weightGrams());
        p.setBasePrice(req.basePrice());
        p.setActive(req.active());
        p.setFeatured(req.featured());
    }

    private String uniqueSlug(Long storeId, String requested, String name, Product current) {
        String base = requested == null || requested.isBlank() ? Slugs.slugify(name) : requested;
        if (base.isBlank()) throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_SLUG", "Nombre inválido");
        if (current != null && base.equals(current.getSlug())) return base;
        String candidate = base;
        for (int i = 2; products.existsByStoreIdAndSlug(storeId, candidate); i++) {
            candidate = base + "-" + i;
        }
        return candidate;
    }

    private void deleteFilesAfterCommit(List<ProductImage> imgs) {
        if (imgs.isEmpty()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                imgs.stream().map(ProductImage::getStorageKey).filter(k -> k != null)
                        .forEach(k -> {
                            try { mediaStorage.delete(k); } catch (RuntimeException ignored) { /* huérfano tolerable */ }
                        });
            }
        });
    }

    static String normalizeSku(String sku) {
        return sku.trim().toUpperCase(Locale.ROOT);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
