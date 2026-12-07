package com.silverstore.product.service;

import com.silverstore.inventory.dto.InventoryDtos.StockLevel;
import com.silverstore.inventory.service.InventoryService;
import com.silverstore.product.dto.ProductDtos.ImageResponse;
import com.silverstore.product.dto.ProductDtos.ProductDetailResponse;
import com.silverstore.product.dto.ProductDtos.VariantResponse;
import com.silverstore.product.entity.Product;
import com.silverstore.product.entity.ProductImage;
import com.silverstore.product.entity.ProductVariant;
import com.silverstore.product.repository.ProductImageRepository;
import com.silverstore.product.repository.ProductVariantRepository;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    private final ProductVariantRepository variants;
    private final ProductImageRepository images;
    private final InventoryService inventory;

    public ProductMapper(ProductVariantRepository variants, ProductImageRepository images, InventoryService inventory) {
        this.variants = variants;
        this.images = images;
        this.inventory = inventory;
    }

    public ProductDetailResponse detail(Product p) {
        List<ProductVariant> vs = variants.findByProductIdOrderByIdAsc(p.getId());
        Map<Long, StockLevel> stock = inventory.stockLevels(p.getStoreId(), vs.stream().map(ProductVariant::getId).toList());
        return new ProductDetailResponse(p.getId(), p.getSku(), p.getName(), p.getSlug(), p.getDescription(),
                p.getMaterial(), p.getFinish(), p.getSupplier(), p.getWeightGrams(), p.getBasePrice(), p.isActive(),
                p.isFeatured(), p.getCategory().getId(), p.getCategory().getName(), p.getCreatedAt(), p.getUpdatedAt(),
                vs.stream().map(v -> variant(v, stock.getOrDefault(v.getId(), StockLevel.EMPTY))).toList(),
                images.findByProductIdOrderByPositionAscIdAsc(p.getId()).stream().map(ProductMapper::image).toList());
    }

    public static VariantResponse variant(ProductVariant v, StockLevel s) {
        return new VariantResponse(v.getId(), v.getSku(), v.getVariantName(), v.getSize(), v.getModel(),
                v.getFinish(), v.getPrice(), v.effectivePrice(), v.isActive(), s.onHand(), s.reserved(), s.available());
    }

    public static ImageResponse image(ProductImage i) {
        return new ImageResponse(i.getId(), i.getImageUrl(), i.getAltText(), i.getPosition(), i.isPrimary());
    }
}
