package com.silverstore.store.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stores")
public class Store {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String slug;
    @Column(name = "whatsapp_number")
    private String whatsappNumber;
    @Column(columnDefinition = "char(3)")
    private String currency = "MXN";
    private String timezone = "America/Mexico_City";
    private boolean active = true;
    private String address;
    @Column(name = "opening_hours")
    private String openingHours;
    @Column(name = "maps_url")
    private String mapsUrl;
    @Column(name = "instagram_url")
    private String instagramUrl;
    @Column(name = "low_stock_threshold")
    private int lowStockThreshold = 1;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Store() {}

    public Store(String name, String slug, String whatsappNumber) {
        this.name = name;
        this.slug = slug;
        this.whatsappNumber = whatsappNumber;
    }

    @PrePersist
    @PreUpdate
    void touch() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public String getWhatsappNumber() { return whatsappNumber; }
    public void setWhatsappNumber(String whatsappNumber) { this.whatsappNumber = whatsappNumber; }
    public String getCurrency() { return currency; }
    public String getTimezone() { return timezone; }
    public boolean isActive() { return active; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getOpeningHours() { return openingHours; }
    public void setOpeningHours(String openingHours) { this.openingHours = openingHours; }
    public String getMapsUrl() { return mapsUrl; }
    public void setMapsUrl(String mapsUrl) { this.mapsUrl = mapsUrl; }
    public String getInstagramUrl() { return instagramUrl; }
    public void setInstagramUrl(String instagramUrl) { this.instagramUrl = instagramUrl; }
    public int getLowStockThreshold() { return lowStockThreshold; }
    public void setLowStockThreshold(int lowStockThreshold) { this.lowStockThreshold = lowStockThreshold; }
}
