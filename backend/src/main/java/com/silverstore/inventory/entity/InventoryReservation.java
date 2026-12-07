package com.silverstore.inventory.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "inventory_reservations")
public class InventoryReservation {

    public enum Status { ACTIVE, RELEASED, CONSUMED, EXPIRED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id")
    private Long storeId;
    @Column(name = "order_id")
    private Long orderId;
    @Column(name = "variant_id")
    private Long variantId;
    private int quantity;
    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;
    @Column(name = "expires_at")
    private Instant expiresAt;
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;

    protected InventoryReservation() {}

    public InventoryReservation(Long storeId, Long orderId, Long variantId, int quantity) {
        this.storeId = storeId;
        this.orderId = orderId;
        this.variantId = variantId;
        this.quantity = quantity;
    }

    @PrePersist
    @PreUpdate
    void touch() { updatedAt = Instant.now(); }

    public void markReleased() { status = Status.RELEASED; }
    public void markConsumed() { status = Status.CONSUMED; }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getVariantId() { return variantId; }
    public int getQuantity() { return quantity; }
    public Status getStatus() { return status; }
}
