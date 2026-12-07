package com.silverstore.catalog.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "categories")
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id", nullable = false, updatable = false)
    private Long storeId;
    @Column(name = "parent_id")
    private Long parentId;
    private String name;
    private String slug;
    private String description;
    @Column(name = "image_url")
    private String imageUrl;
    private boolean active = true;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    protected Category() {}

    public Category(Long storeId, String name, String slug) {
        this.storeId = storeId;
        this.name = name;
        this.slug = slug;
    }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
}
