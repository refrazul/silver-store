package com.silverstore.product.service;

import com.silverstore.audit.service.AuditService;
import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.identity.service.Permissions;
import com.silverstore.inventory.dto.InventoryDtos.StockLevel;
import com.silverstore.inventory.dto.InventoryDtos.StockMovementRequest;
import com.silverstore.inventory.entity.MovementType;
import com.silverstore.inventory.service.InventoryService;
import com.silverstore.product.dto.ProductDtos.VariantRequest;
import com.silverstore.product.dto.ProductDtos.VariantResponse;
import com.silverstore.product.entity.Product;
import com.silverstore.product.entity.ProductVariant;
import com.silverstore.product.repository.ProductRepository;
import com.silverstore.product.repository.ProductVariantRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VariantService {

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final InventoryService inventory;
    private final AuditService audit;

    public VariantService(ProductRepository products, ProductVariantRepository variants, InventoryService inventory,
                          AuditService audit) {
        this.products = products;
        this.variants = variants;
        this.inventory = inventory;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<VariantResponse> list(Long storeId, Long productId) {
        requireProduct(storeId, productId);
        List<ProductVariant> vs = variants.findByProductIdOrderByIdAsc(productId);
        Map<Long, StockLevel> stock = inventory.stockLevels(storeId, vs.stream().map(ProductVariant::getId).toList());
        return vs.stream().map(v -> ProductMapper.variant(v, stock.getOrDefault(v.getId(), StockLevel.EMPTY))).toList();
    }

    @Transactional
    public VariantResponse create(AuthenticatedUser actor, Long productId, VariantRequest req) {
        Product product = requireProduct(actor.storeId(), productId);
        int initialStock = req.initialStock() == null ? 0 : req.initialStock();
        if (initialStock > 0 && !actor.can(Permissions.INVENTORY_WRITE)) {
            throw new AccessDeniedException("Registrar existencias requiere permiso de inventario");
        }
        String sku = ProductService.normalizeSku(req.sku());
        if (variants.existsByStoreIdAndSku(actor.storeId(), sku)) {
            throw new BusinessException("SKU_TAKEN", "Ya existe una variante con el SKU " + sku);
        }
        ProductVariant v = new ProductVariant(actor.storeId(), product, sku, variantName(req));
        apply(v, req);
        variants.save(v);
        inventory.createStockRecord(actor.storeId(), v.getId());
        audit.record(actor, "VARIANT_CREATED", "VARIANT", v.getId(), Map.of("sku", sku, "productId", productId));

        StockLevel stock = StockLevel.EMPTY;
        if (initialStock > 0) {
            stock = inventory.registerMovement(actor,
                    new StockMovementRequest(v.getId(), MovementType.INITIAL, initialStock, "Existencia inicial"));
        }
        return ProductMapper.variant(v, stock);
    }

    @Transactional
    public VariantResponse update(AuthenticatedUser actor, Long productId, Long variantId, VariantRequest req) {
        ProductVariant v = require(actor.storeId(), productId, variantId);
        String sku = ProductService.normalizeSku(req.sku());
        if (!sku.equals(v.getSku()) && variants.existsByStoreIdAndSku(actor.storeId(), sku)) {
            throw new BusinessException("SKU_TAKEN", "Ya existe una variante con el SKU " + sku);
        }
        v.setSku(sku);
        v.setVariantName(variantName(req));
        apply(v, req);
        audit.record(actor, "VARIANT_UPDATED", "VARIANT", v.getId(),
                Map.of("sku", sku, "active", v.isActive(), "price", String.valueOf(v.getPrice())));
        StockLevel stock = inventory.stockLevels(actor.storeId(), List.of(v.getId()))
                .getOrDefault(v.getId(), StockLevel.EMPTY);
        return ProductMapper.variant(v, stock);
    }

    /** No se permite eliminar una variante con movimientos históricos o pedidos: se desactiva. */
    @Transactional
    public void delete(AuthenticatedUser actor, Long productId, Long variantId) {
        ProductVariant v = require(actor.storeId(), productId, variantId);
        if (variants.isReferencedByOrders(variantId)) {
            throw new BusinessException("VARIANT_HAS_HISTORY",
                    "La variante aparece en pedidos. Desactívala en lugar de eliminarla.");
        }
        inventory.deleteStockRecord(actor.storeId(), variantId);
        variants.delete(v);
        audit.record(actor, "VARIANT_DELETED", "VARIANT", variantId, Map.of("sku", v.getSku()));
    }

    private void apply(ProductVariant v, VariantRequest req) {
        v.setSize(blankToNull(req.size()));
        v.setModel(blankToNull(req.model()));
        v.setFinish(blankToNull(req.finish()));
        v.setPrice(req.price());
        v.setActive(req.active());
    }

    /** Si no se indica nombre, se arma con los atributos: "Talla 7 · Corazón · Brillante". */
    static String variantName(VariantRequest req) {
        if (req.variantName() != null && !req.variantName().isBlank()) return req.variantName().trim();
        List<String> parts = new ArrayList<>();
        if (req.size() != null && !req.size().isBlank()) parts.add("Talla " + req.size().trim());
        if (req.model() != null && !req.model().isBlank()) parts.add(req.model().trim());
        if (req.finish() != null && !req.finish().isBlank()) parts.add(req.finish().trim());
        return parts.isEmpty() ? "Única" : String.join(" · ", parts);
    }

    private Product requireProduct(Long storeId, Long productId) {
        return products.findByIdAndStoreId(productId, storeId)
                .orElseThrow(() -> new NotFoundException("Producto", productId));
    }

    private ProductVariant require(Long storeId, Long productId, Long variantId) {
        return variants.findByIdAndStoreId(variantId, storeId)
                .filter(v -> v.getProduct().getId().equals(productId))
                .orElseThrow(() -> new NotFoundException("Variante", variantId));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
