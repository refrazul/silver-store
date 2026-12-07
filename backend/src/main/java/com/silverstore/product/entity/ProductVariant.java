package com.silverstore.product.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/** Combinación vendible (talla, modelo, acabado) con SKU propio e inventario independiente. */
@Entity
@Table(name = "product_variants")
public class ProductVariant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id", nullable = false, updatable = false)
    private Long storeId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", updatable = false)
    private Product product;
    private String sku;
    @Column(name = "variant_name")
    private String variantName;
    private String size;
    private String model;
    private String finish;
    /** Precio propio; si es nulo aplica el precio base del producto. */
    private BigDecimal price;
    private boolean active = true;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected ProductVariant() {}

    public ProductVariant(Long storeId, Product product, String sku, String variantName) {
        this.storeId = storeId;
        this.product = product;
        this.sku = sku;
        this.variantName = variantName;
    }

    public BigDecimal effectivePrice() {
        return price != null ? price : product.getBasePrice();
    }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public Product getProduct() { return product; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getVariantName() { return variantName; }
    public void setVariantName(String variantName) { this.variantName = variantName; }
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getFinish() { return finish; }
    public void setFinish(String finish) { this.finish = finish; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
