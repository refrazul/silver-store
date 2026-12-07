package com.silverstore.inventory.service;

import com.silverstore.audit.service.AuditService;
import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.inventory.dto.InventoryDtos.StockLevel;
import com.silverstore.inventory.dto.InventoryDtos.StockLine;
import com.silverstore.inventory.dto.InventoryDtos.StockMovementRequest;
import com.silverstore.inventory.entity.Inventory;
import com.silverstore.inventory.entity.InventoryMovement;
import com.silverstore.inventory.entity.InventoryReservation;
import com.silverstore.inventory.entity.MovementType;
import com.silverstore.inventory.repository.InventoryMovementRepository;
import com.silverstore.inventory.repository.InventoryRepository;
import com.silverstore.inventory.repository.InventoryReservationRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Único punto de modificación de existencias. Reglas:
 * <ul>
 *   <li>Toda entrada/salida genera un movimiento inmutable con el saldo resultante.</li>
 *   <li>La fila de inventario se bloquea (SELECT ... FOR UPDATE) antes de modificarla.</li>
 *   <li>Varias filas se bloquean en orden ascendente de variante para evitar interbloqueos.</li>
 *   <li>Reservas e inventario se actualizan en la misma transacción.</li>
 * </ul>
 */
@Service
public class InventoryService {

    public static final String REF_ORDER = "ORDER";

    private final InventoryRepository inventory;
    private final InventoryMovementRepository movements;
    private final InventoryReservationRepository reservations;
    private final AuditService audit;

    public InventoryService(InventoryRepository inventory, InventoryMovementRepository movements,
                            InventoryReservationRepository reservations, AuditService audit) {
        this.inventory = inventory;
        this.movements = movements;
        this.reservations = reservations;
        this.audit = audit;
    }

    /** Crea la fila de existencias (en cero) de una variante nueva. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void createStockRecord(Long storeId, Long variantId) {
        inventory.save(new Inventory(storeId, variantId));
    }

    /** Elimina la fila de existencias de una variante sin historial. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteStockRecord(Long storeId, Long variantId) {
        if (movements.existsByVariantId(variantId)) {
            throw new BusinessException("VARIANT_HAS_HISTORY",
                    "La variante tiene movimientos de inventario. Desactívala en lugar de eliminarla.");
        }
        inventory.deleteByVariant(storeId, variantId);
    }

    @Transactional(readOnly = true)
    public boolean hasMovements(Long variantId) {
        return movements.existsByVariantId(variantId);
    }

    @Transactional(readOnly = true)
    public Map<Long, StockLevel> stockLevels(Long storeId, Collection<Long> variantIds) {
        Map<Long, StockLevel> result = new HashMap<>();
        if (variantIds.isEmpty()) return result;
        for (Inventory i : inventory.findByStoreIdAndVariantIdIn(storeId, variantIds)) {
            result.put(i.getVariantId(), new StockLevel(i.getQuantityOnHand(), i.getQuantityReserved()));
        }
        return result;
    }

    /** Registra una entrada, salida o ajuste manual desde el panel. */
    @Transactional
    public StockLevel registerMovement(AuthenticatedUser actor, StockMovementRequest req) {
        MovementType type = req.type();
        String reason = req.reason() == null || req.reason().isBlank() ? null : req.reason().trim();
        if (type.isReasonRequired() && reason == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "REASON_REQUIRED", "Los ajustes requieren un motivo");
        }
        if (type == MovementType.INITIAL && movements.existsByVariantId(req.variantId())) {
            throw new BusinessException("INITIAL_ALREADY_REGISTERED",
                    "La existencia inicial ya fue registrada; usa una entrada o un ajuste");
        }
        Inventory row = lock(actor.storeId(), req.variantId());
        if (type.isInbound()) row.receive(req.quantity());
        else row.dispatch(req.quantity());

        movements.save(new InventoryMovement(actor.storeId(), req.variantId(), actor.id(), type, req.quantity(),
                reason, null, null, row.getQuantityOnHand()));
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("type", type.name());
        details.put("quantity", req.quantity());
        details.put("balanceAfter", row.getQuantityOnHand());
        if (reason != null) details.put("reason", reason);
        audit.record(actor, "INVENTORY_MOVEMENT", "VARIANT", req.variantId(), details);
        return new StockLevel(row.getQuantityOnHand(), row.getQuantityReserved());
    }

    /** Reserva las existencias de un pedido confirmado. Todo o nada. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserveForOrder(Long storeId, Long orderId, List<StockLine> lines) {
        for (Map.Entry<Long, Integer> e : aggregate(lines).entrySet()) {
            Inventory row = lock(storeId, e.getKey());
            row.reserve(e.getValue());
            reservations.save(new InventoryReservation(storeId, orderId, e.getKey(), e.getValue()));
        }
    }

    /** Libera las reservas activas de un pedido (cancelación o expiración). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseForOrder(Long storeId, Long orderId) {
        for (InventoryReservation r : activeReservationsSorted(storeId, orderId)) {
            lock(storeId, r.getVariantId()).release(r.getQuantity());
            r.markReleased();
        }
    }

    /** Entrega: consume las reservas y registra la salida definitiva (SALE). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void consumeForOrder(Long storeId, Long orderId, Long userId) {
        List<InventoryReservation> active = activeReservationsSorted(storeId, orderId);
        if (active.isEmpty()) {
            throw new BusinessException("NO_RESERVATIONS", "El pedido no tiene mercancía reservada");
        }
        for (InventoryReservation r : active) {
            Inventory row = lock(storeId, r.getVariantId());
            row.consumeReserved(r.getQuantity());
            r.markConsumed();
            movements.save(new InventoryMovement(storeId, r.getVariantId(), userId, MovementType.SALE,
                    r.getQuantity(), null, REF_ORDER, orderId, row.getQuantityOnHand()));
        }
    }

    private List<InventoryReservation> activeReservationsSorted(Long storeId, Long orderId) {
        return reservations.findByStoreIdAndOrderIdAndStatus(storeId, orderId, InventoryReservation.Status.ACTIVE)
                .stream().sorted((a, b) -> a.getVariantId().compareTo(b.getVariantId())).toList();
    }

    private Inventory lock(Long storeId, Long variantId) {
        return inventory.findForUpdate(storeId, variantId)
                .orElseThrow(() -> new NotFoundException("Inventario de variante", variantId));
    }

    /** Suma cantidades por variante, ordenadas por id (orden de bloqueo). */
    private static Map<Long, Integer> aggregate(List<StockLine> lines) {
        Map<Long, Integer> byVariant = new TreeMap<>();
        lines.forEach(l -> byVariant.merge(l.variantId(), l.quantity(), Integer::sum));
        return byVariant;
    }
}
