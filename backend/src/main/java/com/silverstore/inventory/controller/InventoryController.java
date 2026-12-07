package com.silverstore.inventory.controller;

import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.common.web.PageResponse;
import com.silverstore.inventory.dto.InventoryDtos.InventoryResponse;
import com.silverstore.inventory.dto.InventoryDtos.MovementResponse;
import com.silverstore.inventory.dto.InventoryDtos.StockLevel;
import com.silverstore.inventory.dto.InventoryDtos.StockMovementRequest;
import com.silverstore.inventory.service.InventoryMovementService;
import com.silverstore.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** El controlador nunca modifica la base: toda operación pasa por InventoryService (transaccional). */
@RestController
@RequestMapping("/api/v1/admin/inventory")
public class InventoryController {

    private final InventoryService inventoryService;
    private final InventoryMovementService queries;

    public InventoryController(InventoryService inventoryService, InventoryMovementService queries) {
        this.inventoryService = inventoryService;
        this.queries = queries;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('INVENTORY_READ')")
    public PageResponse<InventoryResponse> list(@AuthenticationPrincipal AuthenticatedUser user,
                                                @RequestParam(required = false) String q,
                                                @RequestParam(defaultValue = "false") boolean lowStock,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "50") int size) {
        return queries.search(user.storeId(), q, lowStock, page, size);
    }

    @GetMapping("/movements")
    @PreAuthorize("hasAuthority('INVENTORY_READ')")
    public PageResponse<MovementResponse> history(@AuthenticationPrincipal AuthenticatedUser user,
                                                  @RequestParam(required = false) Long variantId,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "50") int size) {
        return queries.history(user.storeId(), variantId, page, size);
    }

    @PostMapping("/movements")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
    public StockLevel register(@AuthenticationPrincipal AuthenticatedUser user,
                               @Valid @RequestBody StockMovementRequest req) {
        return inventoryService.registerMovement(user, req);
    }
}
