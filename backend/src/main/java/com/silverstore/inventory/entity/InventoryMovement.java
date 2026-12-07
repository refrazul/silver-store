package com.silverstore.inventory.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/** Movimiento inmutable (también protegido por trigger en la base). Las correcciones son compensatorias. */
@Entity
@Immutable
@Table(name = "inventory_movements")
public class InventoryMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id")
    private Long storeId;
    @Column(name = "variant_id")
    private Long variantId;
    @Column(name = "user_id")
    private Long userId;
    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type")
    private MovementType movementType;
    private int quantity;
    private String reason;
    @Column(name = "reference_type")
    private String referenceType;
    @Column(name = "reference_id")
    private Long referenceId;
    @Column(name = "balance_after")
    private int balanceAfter;
    @Column(name = "created_at")
    private Instant createdAt;

    protected InventoryMovement() {}

    public InventoryMovement(Long storeId, Long variantId, Long userId, MovementType type, int quantity,
                             String reason, String referenceType, Long referenceId, int balanceAfter) {
        this.storeId = storeId;
        this.variantId = variantId;
        this.userId = userId;
        this.movementType = type;
        this.quantity = quantity;
        this.reason = reason;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.balanceAfter = balanceAfter;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getVariantId() { return variantId; }
    public MovementType getMovementType() { return movementType; }
    public int getQuantity() { return quantity; }
    public int getBalanceAfter() { return balanceAfter; }
}
