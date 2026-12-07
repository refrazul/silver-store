package com.silverstore.product.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "product_images")
public class ProductImage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id", nullable = false, updatable = false)
    private Long storeId;
    @Column(name = "product_id", nullable = false, updatable = false)
    private Long productId;
    @Column(name = "image_url")
    private String imageUrl;
    @Column(name = "storage_key")
    private String storageKey;
    @Column(name = "alt_text")
    private String altText;
    private int position;
    @Column(name = "is_primary")
    private boolean primary;

    protected ProductImage() {}

    public ProductImage(Long storeId, Long productId, String storageKey, String imageUrl, String altText, int position) {
        this.storeId = storeId;
        this.productId = productId;
        this.storageKey = storageKey;
        this.imageUrl = imageUrl;
        this.altText = altText;
        this.position = position;
    }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public Long getProductId() { return productId; }
    public String getImageUrl() { return imageUrl; }
    public String getStorageKey() { return storageKey; }
    public String getAltText() { return altText; }
    public void setAltText(String altText) { this.altText = altText; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public boolean isPrimary() { return primary; }
    public void setPrimary(boolean primary) { this.primary = primary; }
}
