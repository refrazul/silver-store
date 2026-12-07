package com.silverstore.inventory.dto;

import com.silverstore.inventory.entity.MovementType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class InventoryDtos {
    private InventoryDtos() {}

    public record StockLevel(int onHand, int reserved) {
        public static final StockLevel EMPTY = new StockLevel(0, 0);
        public int available() { return onHand - reserved; }
    }

    /** Fila del listado de existencias del panel. */
    public record InventoryResponse(Long variantId, Long productId, String sku, String productName,
                                    String variantName, boolean variantActive, boolean productActive,
                                    int onHand, int reserved) {
        public int getAvailable() { return onHand - reserved; }
    }

    public record StockMovementRequest(
            @NotNull Long variantId,
            @NotNull MovementType type,
            @Min(1) @Max(100000) int quantity,
            @Size(max = 250) String reason) {}

    public record MovementResponse(Long id, Long variantId, String sku, String productName, String variantName,
                                   MovementType type, int quantity, int balanceAfter, String reason,
                                   String referenceType, Long referenceId, String userName, Instant createdAt) {}

    /** Línea a reservar/consumir para un pedido. */
    public record StockLine(Long variantId, int quantity) {}
}
