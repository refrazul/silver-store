package com.silverstore.store.controller;

import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.inventory.repository.InventoryRepository;
import com.silverstore.order.entity.OrderStatus;
import com.silverstore.order.repository.CustomerOrderRepository;
import com.silverstore.product.repository.ProductRepository;
import com.silverstore.product.repository.ProductVariantRepository;
import com.silverstore.store.dto.StoreDtos.DashboardResponse;
import com.silverstore.store.service.StoreContext;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final InventoryRepository inventory;
    private final CustomerOrderRepository orders;
    private final StoreContext storeContext;

    public DashboardController(ProductRepository products, ProductVariantRepository variants,
                               InventoryRepository inventory, CustomerOrderRepository orders, StoreContext storeContext) {
        this.products = products;
        this.variants = variants;
        this.inventory = inventory;
        this.orders = orders;
        this.storeContext = storeContext;
    }

    @GetMapping("/api/v1/admin/dashboard")
    @Transactional(readOnly = true)
    public DashboardResponse dashboard(@AuthenticationPrincipal AuthenticatedUser user) {
        Long s = user.storeId();
        int threshold = storeContext.store(s).getLowStockThreshold();
        return new DashboardResponse(
                products.countByStoreIdAndActiveTrue(s),
                variants.countByStoreIdAndActiveTrue(s),
                inventory.totalUnits(s),
                inventory.countLowStock(s, threshold),
                orders.countByStoreIdAndStatus(s, OrderStatus.PENDING),
                orders.countByStoreIdAndStatus(s, OrderStatus.CONFIRMED)
                        + orders.countByStoreIdAndStatus(s, OrderStatus.PREPARING),
                orders.countByStoreIdAndStatus(s, OrderStatus.READY));
    }
}
