package com.silverstore.product.service;

import com.silverstore.audit.service.AuditService;
import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.media.storage.MediaKeys;
import com.silverstore.media.storage.MediaStorage;
import com.silverstore.product.dto.ProductDtos.AddImageRequest;
import com.silverstore.product.dto.ProductDtos.ImageResponse;
import com.silverstore.product.entity.Product;
import com.silverstore.product.entity.ProductImage;
import com.silverstore.product.repository.ProductImageRepository;
import com.silverstore.product.repository.ProductRepository;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class ProductImageService {

    private final ProductRepository products;
    private final ProductImageRepository images;
    private final MediaStorage storage;
    private final AuditService audit;

    public ProductImageService(ProductRepository products, ProductImageRepository images, MediaStorage storage,
                               AuditService audit) {
        this.products = products;
        this.images = images;
        this.storage = storage;
        this.audit = audit;
    }

    /** Registra en el producto una imagen ya subida al almacén. */
    @Transactional
    public ImageResponse add(AuthenticatedUser actor, Long productId, AddImageRequest req) {
        Product product = requireProduct(actor.storeId(), productId);
        if (!MediaKeys.belongsTo(req.key(), actor.storeId(), productId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_KEY", "La imagen no pertenece a este producto");
        }
        List<ProductImage> existing = images.findByProductIdOrderByPositionAscIdAsc(productId);
        boolean primary = req.primary() || existing.stream().noneMatch(ProductImage::isPrimary);
        if (primary) clearPrimary(existing);
        String alt = req.altText() == null || req.altText().isBlank() ? product.getName() : req.altText().trim();
        ProductImage img = new ProductImage(actor.storeId(), productId, req.key(), storage.publicUrl(req.key()), alt,
                images.maxPosition(productId) + 1);
        img.setPrimary(primary);
        images.save(img);
        audit.record(actor, "IMAGE_ADDED", "PRODUCT", productId, Map.of("imageId", img.getId()));
        return ProductMapper.image(img);
    }

    @Transactional
    public ImageResponse setPrimary(AuthenticatedUser actor, Long productId, Long imageId) {
        ProductImage img = require(actor.storeId(), productId, imageId);
        clearPrimary(images.findByProductIdOrderByPositionAscIdAsc(productId));
        img.setPrimary(true);
        audit.record(actor, "IMAGE_PRIMARY_SET", "PRODUCT", productId, Map.of("imageId", imageId));
        return ProductMapper.image(img);
    }

    @Transactional
    public void delete(AuthenticatedUser actor, Long productId, Long imageId) {
        ProductImage img = require(actor.storeId(), productId, imageId);
        boolean wasPrimary = img.isPrimary();
        images.delete(img);
        images.flush();
        if (wasPrimary) {
            images.findByProductIdOrderByPositionAscIdAsc(productId).stream().findFirst()
                    .ifPresent(next -> next.setPrimary(true));
        }
        audit.record(actor, "IMAGE_DELETED", "PRODUCT", productId, Map.of("imageId", imageId));
        String key = img.getStorageKey();
        if (key != null) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try { storage.delete(key); } catch (RuntimeException ignored) { /* huérfano tolerable */ }
                }
            });
        }
    }

    /** Índice único parcial: se desmarca y se sincroniza antes de marcar la nueva principal. */
    private void clearPrimary(List<ProductImage> list) {
        boolean changed = false;
        for (ProductImage i : list) {
            if (i.isPrimary()) { i.setPrimary(false); changed = true; }
        }
        if (changed) images.flush();
    }

    private Product requireProduct(Long storeId, Long productId) {
        return products.findByIdAndStoreId(productId, storeId)
                .orElseThrow(() -> new NotFoundException("Producto", productId));
    }

    private ProductImage require(Long storeId, Long productId, Long imageId) {
        return images.findByIdAndProductIdAndStoreId(imageId, productId, storeId)
                .orElseThrow(() -> new NotFoundException("Imagen", imageId));
    }
}
