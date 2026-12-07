package com.silverstore.product.service;

import com.silverstore.catalog.dto.CategoryDtos.CategoryResponse;
import com.silverstore.catalog.service.CategoryService;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.web.PageResponse;
import com.silverstore.common.web.Pages;
import com.silverstore.inventory.dto.InventoryDtos.StockLevel;
import com.silverstore.inventory.service.InventoryService;
import com.silverstore.product.dto.ProductDtos.PublicImage;
import com.silverstore.product.dto.ProductDtos.PublicProductCard;
import com.silverstore.product.dto.ProductDtos.PublicProductDetail;
import com.silverstore.product.dto.ProductDtos.PublicVariant;
import com.silverstore.product.entity.Product;
import com.silverstore.product.entity.ProductImage;
import com.silverstore.product.entity.ProductVariant;
import com.silverstore.product.repository.ProductImageRepository;
import com.silverstore.product.repository.ProductRepository;
import com.silverstore.product.repository.ProductVariantRepository;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultas del catálogo público. La disponibilidad se calcula del inventario, nunca se guarda aparte. */
@Service
@Transactional(readOnly = true)
public class ProductQueryService {

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final ProductImageRepository images;
    private final InventoryService inventory;
    private final CategoryService categories;

    public ProductQueryService(ProductRepository products, ProductVariantRepository variants,
                               ProductImageRepository images, InventoryService inventory, CategoryService categories) {
        this.products = products;
        this.variants = variants;
        this.images = images;
        this.inventory = inventory;
        this.categories = categories;
    }

    public PageResponse<PublicProductCard> search(Long storeId, String q, String categorySlug, String material,
                                                  Boolean featured, String sort, int page, int size) {
        Long categoryId = null;
        if (categorySlug != null && !categorySlug.isBlank()) {
            CategoryResponse c = categories.getActiveBySlug(storeId, categorySlug);
            categoryId = c.id();
        }
        Sort order = switch (sort == null ? "" : sort) {
            case "price_asc" -> Sort.by("basePrice").ascending();
            case "price_desc" -> Sort.by("basePrice").descending();
            case "name" -> Sort.by("name").ascending();
            default -> Sort.by(Sort.Direction.DESC, "featured", "createdAt");
        };
        Page<Product> result = products.publicSearch(storeId, Pages.likePattern(q), categoryId,
                material == null || material.isBlank() ? null : material, featured, Pages.of(page, size, order));
        List<Long> ids = result.getContent().stream().map(Product::getId).toList();
        if (ids.isEmpty()) return PageResponse.of(result, p -> null);

        Map<Long, List<ProductVariant>> byProduct = variants.findByProducts(storeId, ids).stream()
                .filter(ProductVariant::isActive)
                .collect(Collectors.groupingBy(v -> v.getProduct().getId()));
        Map<Long, StockLevel> stock = inventory.stockLevels(storeId,
                byProduct.values().stream().flatMap(List::stream).map(ProductVariant::getId).toList());
        Map<Long, ProductImage> imageByProduct = new HashMap<>();
        images.findForProducts(storeId, ids).forEach(i -> imageByProduct.putIfAbsent(i.getProductId(), i));

        return PageResponse.of(result, p -> {
            List<ProductVariant> vs = byProduct.getOrDefault(p.getId(), List.of());
            ProductImage img = imageByProduct.get(p.getId());
            boolean available = vs.stream().anyMatch(v -> stock.getOrDefault(v.getId(), StockLevel.EMPTY).available() > 0);
            return new PublicProductCard(p.getSlug(), p.getName(), p.getCategory().getName(), p.getCategory().getSlug(),
                    p.getMaterial(), min(vs, p), max(vs, p), img == null ? null : img.getImageUrl(),
                    img == null ? null : img.getAltText(), available, p.isFeatured());
        });
    }

    public PublicProductDetail bySlug(Long storeId, String slug) {
        Product p = products.findByStoreIdAndSlug(storeId, slug)
                .filter(Product::isActive)
                .filter(x -> x.getCategory().isActive())
                .orElseThrow(() -> new NotFoundException("Producto", slug));
        List<ProductVariant> vs = variants.findByProductIdOrderByIdAsc(p.getId()).stream()
                .filter(ProductVariant::isActive).toList();
        Map<Long, StockLevel> stock = inventory.stockLevels(storeId, vs.stream().map(ProductVariant::getId).toList());
        List<PublicImage> imgs = images.findByProductIdOrderByPositionAscIdAsc(p.getId()).stream()
                .sorted(Comparator.comparing(ProductImage::isPrimary).reversed())
                .map(i -> new PublicImage(i.getImageUrl(), i.getAltText())).toList();
        List<PublicVariant> pvs = vs.stream().map(v -> new PublicVariant(v.getId(), v.getVariantName(), v.getSize(),
                v.getModel(), v.getFinish(), v.effectivePrice(),
                Math.max(stock.getOrDefault(v.getId(), StockLevel.EMPTY).available(), 0))).toList();
        return new PublicProductDetail(p.getSlug(), p.getSku(), p.getName(), p.getDescription(), p.getMaterial(),
                p.getFinish(), p.getWeightGrams(), p.getCategory().getName(), p.getCategory().getSlug(),
                min(vs, p), max(vs, p), imgs, pvs);
    }

    public List<String> materials(Long storeId) {
        return products.findMaterials(storeId);
    }

    private static BigDecimal min(List<ProductVariant> vs, Product p) {
        return vs.stream().map(ProductVariant::effectivePrice).min(BigDecimal::compareTo).orElse(p.getBasePrice());
    }

    private static BigDecimal max(List<ProductVariant> vs, Product p) {
        return vs.stream().map(ProductVariant::effectivePrice).max(BigDecimal::compareTo).orElse(p.getBasePrice());
    }
}
