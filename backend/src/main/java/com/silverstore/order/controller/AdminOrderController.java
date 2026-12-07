package com.silverstore.order.controller;

import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.common.web.PageResponse;
import com.silverstore.order.dto.OrderDtos.CancelOrderRequest;
import com.silverstore.order.dto.OrderDtos.InternalNotesRequest;
import com.silverstore.order.dto.OrderDtos.OrderResponse;
import com.silverstore.order.dto.OrderDtos.OrderSummaryResponse;
import com.silverstore.order.entity.OrderStatus;
import com.silverstore.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {

    private final OrderService orders;

    public AdminOrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ORDER_READ')")
    public PageResponse<OrderSummaryResponse> list(@AuthenticationPrincipal AuthenticatedUser user,
                                                   @RequestParam(required = false) OrderStatus status,
                                                   @RequestParam(required = false) String q,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "25") int size) {
        return orders.search(user.storeId(), status, q, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ORDER_READ')")
    public OrderResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return orders.get(user.storeId(), id);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    public OrderResponse confirm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return orders.confirm(user, id);
    }

    @PostMapping("/{id}/prepare")
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    public OrderResponse prepare(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return orders.prepare(user, id);
    }

    @PostMapping("/{id}/ready")
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    public OrderResponse ready(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return orders.ready(user, id);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    public OrderResponse complete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return orders.complete(user, id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    public OrderResponse cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                @Valid @RequestBody(required = false) CancelOrderRequest req) {
        return orders.cancel(user, id, req == null ? null : req.reason());
    }

    @PutMapping("/{id}/notes")
    @PreAuthorize("hasAuthority('ORDER_WRITE')")
    public OrderResponse notes(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                               @Valid @RequestBody InternalNotesRequest req) {
        return orders.updateNotes(user, id, req.internalNotes());
    }
}
