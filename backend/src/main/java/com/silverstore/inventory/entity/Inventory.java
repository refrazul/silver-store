package com.silverstore.inventory.entity;

import com.silverstore.inventory.exception.InsufficientStockException;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * Existencia de una variante. Disponible = existencia - reservado.
 * Sólo se modifica a través de InventoryService, con la fila bloqueada (SELECT ... FOR UPDATE).
 */
@Entity
@Table(name = "inventory")
public class Inventory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id", nullable = false, updatable = false)
    private Long storeId;
    @Column(name = "variant_id", nullable = false, updatable = false)
    private Long variantId;
    @Column(name = "quantity_on_hand")
    private int quantityOnHand;
    @Column(name = "quantity_reserved")
    private int quantityReserved;
    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Inventory() {}

    public Inventory(Long storeId, Long variantId) {
        this.storeId = storeId;
        this.variantId = variantId;
    }

    @PrePersist
    @PreUpdate
    void touch() { updatedAt = Instant.now(); }

    public int available() { return quantityOnHand - quantityReserved; }

    /** Entrada de mercancía. */
    public void receive(int qty) {
        requirePositive(qty);
        quantityOnHand += qty;
    }

    /** Salida directa: nunca puede tomar unidades reservadas para otro pedido. */
    public void dispatch(int qty) {
        requirePositive(qty);
        if (qty > available()) throw new InsufficientStockException(variantId, qty, available());
        quantityOnHand -= qty;
    }

    public void reserve(int qty) {
        requirePositive(qty);
        if (qty > available()) throw new InsufficientStockException(variantId, qty, available());
        quantityReserved += qty;
    }

    public void release(int qty) {
        requirePositive(qty);
        if (qty > quantityReserved) throw new IllegalStateException("Liberación mayor a lo reservado");
        quantityReserved -= qty;
    }

    /** Entrega de un pedido reservado: sale de la existencia y de lo reservado. */
    public void consumeReserved(int qty) {
        requirePositive(qty);
        if (qty > quantityReserved) throw new IllegalStateException("Consumo mayor a lo reservado");
        quantityReserved -= qty;
        quantityOnHand -= qty;
    }

    private static void requirePositive(int qty) {
        if (qty <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor a cero");
    }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public Long getVariantId() { return variantId; }
    public int getQuantityOnHand() { return quantityOnHand; }
    public int getQuantityReserved() { return quantityReserved; }
}
