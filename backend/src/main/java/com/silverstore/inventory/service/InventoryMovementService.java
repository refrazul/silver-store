package com.silverstore.inventory.service;

import com.silverstore.common.web.PageResponse;
import com.silverstore.common.web.Pages;
import com.silverstore.inventory.dto.InventoryDtos.InventoryResponse;
import com.silverstore.inventory.dto.InventoryDtos.MovementResponse;
import com.silverstore.inventory.repository.InventoryMovementRepository;
import com.silverstore.inventory.repository.InventoryRepository;
import com.silverstore.store.service.StoreContext;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultas de existencias e historial (sólo lectura). */
@Service
@Transactional(readOnly = true)
public class InventoryMovementService {

    private final InventoryRepository inventory;
    private final InventoryMovementRepository movements;
    private final StoreContext storeContext;

    public InventoryMovementService(InventoryRepository inventory, InventoryMovementRepository movements,
                                    StoreContext storeContext) {
        this.inventory = inventory;
        this.movements = movements;
        this.storeContext = storeContext;
    }

    public PageResponse<InventoryResponse> search(Long storeId, String q, boolean lowStock, int page, int size) {
        int threshold = storeContext.store(storeId).getLowStockThreshold();
        return PageResponse.of(inventory.search(storeId, Pages.likePattern(q), lowStock, threshold,
                Pages.of(page, size, Sort.unsorted())), r -> r);
    }

    public PageResponse<MovementResponse> history(Long storeId, Long variantId, int page, int size) {
        return PageResponse.of(movements.history(storeId, variantId, Pages.of(page, size, Sort.unsorted())), m -> m);
    }
}
