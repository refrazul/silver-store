package com.silverstore.order.service;

import com.silverstore.audit.service.AuditService;
import com.silverstore.common.exception.BusinessException;
import com.silverstore.common.exception.NotFoundException;
import com.silverstore.common.security.AuthenticatedUser;
import com.silverstore.common.web.PageResponse;
import com.silverstore.common.web.Pages;
import com.silverstore.inventory.dto.InventoryDtos.StockLevel;
import com.silverstore.inventory.dto.InventoryDtos.StockLine;
import com.silverstore.inventory.service.InventoryService;
import com.silverstore.notification.WhatsAppMessageBuilder;
import com.silverstore.order.dto.OrderDtos.CreateOrderRequest;
import com.silverstore.order.dto.OrderDtos.OrderCreatedResponse;
import com.silverstore.order.dto.OrderDtos.OrderItemResponse;
import com.silverstore.order.dto.OrderDtos.OrderLineRequest;
import com.silverstore.order.dto.OrderDtos.OrderResponse;
import com.silverstore.order.dto.OrderDtos.OrderSummaryResponse;
import com.silverstore.order.entity.Customer;
import com.silverstore.order.entity.CustomerOrder;
import com.silverstore.order.entity.OrderItem;
import com.silverstore.order.entity.OrderStatus;
import com.silverstore.order.repository.CustomerOrderRepository;
import com.silverstore.order.repository.CustomerRepository;
import com.silverstore.product.entity.ProductVariant;
import com.silverstore.product.repository.ProductVariantRepository;
import com.silverstore.store.entity.Store;
import com.silverstore.store.service.StoreContext;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final CustomerOrderRepository orders;
    private final CustomerRepository customers;
    private final ProductVariantRepository variants;
    private final InventoryService inventory;
    private final StoreContext storeContext;
    private final OrderNumberGenerator numbers;
    private final WhatsAppMessageBuilder whatsapp;
    private final AuditService audit;

    public OrderService(CustomerOrderRepository orders, CustomerRepository customers, ProductVariantRepository variants,
                        InventoryService inventory, StoreContext storeContext, OrderNumberGenerator numbers,
                        WhatsAppMessageBuilder whatsapp, AuditService audit) {
        this.orders = orders;
        this.customers = customers;
        this.variants = variants;
        this.inventory = inventory;
        this.storeContext = storeContext;
        this.numbers = numbers;
        this.whatsapp = whatsapp;
        this.audit = audit;
    }

    // ---------------- Solicitud pública ----------------

    /**
     * Registra la solicitud del cliente con precios congelados. Queda PENDING y NO descuenta ni reserva
     * inventario: la reserva ocurre al confirmar.
     */
    @Transactional
    public OrderCreatedResponse createFromStorefront(CreateOrderRequest req) {
        Long storeId = storeContext.publicStoreId();
        Store store = storeContext.store(storeId);

        Map<Long, Integer> qtyByVariant = new LinkedHashMap<>();
        for (OrderLineRequest line : req.items()) qtyByVariant.merge(line.variantId(), line.quantity(), Integer::sum);

        Map<Long, ProductVariant> found = variants.findWithProduct(storeId, qtyByVariant.keySet()).stream()
                .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
        Map<Long, StockLevel> stock = inventory.stockLevels(storeId, qtyByVariant.keySet());

        String phone = req.customerPhone().replaceAll("[^0-9+]", "");
        Customer customer = customers.findFirstByStoreIdAndPhoneOrderByIdAsc(storeId, phone)
                .orElseGet(() -> customers.save(new Customer(storeId, req.customerName().trim(), phone)));
        customer.setFullName(req.customerName().trim());

        CustomerOrder order = new CustomerOrder(storeId, customer, uniqueNumber(storeId, store),
                req.notes() == null || req.notes().isBlank() ? null : req.notes().trim());
        for (Map.Entry<Long, Integer> e : qtyByVariant.entrySet()) {
            ProductVariant v = found.get(e.getKey());
            if (v == null || !v.isActive() || !v.getProduct().isActive()) {
                throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "VARIANT_UNAVAILABLE",
                        "Uno de los productos ya no está disponible");
            }
            int available = stock.getOrDefault(v.getId(), StockLevel.EMPTY).available();
            if (e.getValue() > available) {
                throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "INSUFFICIENT_STOCK",
                        "Sólo hay " + Math.max(available, 0) + " pieza(s) disponibles de " + v.getProduct().getName()
                                + " (" + v.getVariantName() + ")");
            }
            order.addItem(new OrderItem(order, v.getId(), v.getProduct().getName(), v.getVariantName(), v.getSku(),
                    e.getValue(), v.effectivePrice()));
        }
        orders.save(order);
        audit.record(storeId, null, "ORDER_REQUESTED", "ORDER", order.getId(),
                Map.of("orderNumber", order.getOrderNumber(), "total", order.getTotal()));

        String message = whatsapp.orderRequest(store.getName(), order);
        return new OrderCreatedResponse(order.getOrderNumber(), order.getTotal(),
                whatsapp.link(store.getWhatsappNumber(), message), message);
    }

    // ---------------- Administración ----------------

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> search(Long storeId, OrderStatus status, String q, int page, int size) {
        return PageResponse.of(orders.search(storeId, status, Pages.likePattern(q),
                Pages.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))), OrderSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long storeId, Long id) {
        return toResponse(require(storeId, id));
    }

    /** Confirma disponibilidad y reserva la mercancía (todo o nada). */
    @Transactional
    public OrderResponse confirm(AuthenticatedUser actor, Long id) {
        CustomerOrder order = require(actor.storeId(), id);
        order.transitionTo(OrderStatus.CONFIRMED);
        List<StockLine> lines = new ArrayList<>();
        for (OrderItem i : order.getItems()) {
            if (i.getVariantId() == null) {
                throw new BusinessException("VARIANT_REMOVED", "Un artículo del pedido ya no existe en el catálogo");
            }
            lines.add(new StockLine(i.getVariantId(), i.getQuantity()));
        }
        inventory.reserveForOrder(actor.storeId(), order.getId(), lines);
        return transitioned(actor, order, "ORDER_CONFIRMED");
    }

    @Transactional
    public OrderResponse prepare(AuthenticatedUser actor, Long id) {
        CustomerOrder order = require(actor.storeId(), id);
        order.transitionTo(OrderStatus.PREPARING);
        return transitioned(actor, order, "ORDER_PREPARING");
    }

    @Transactional
    public OrderResponse ready(AuthenticatedUser actor, Long id) {
        CustomerOrder order = require(actor.storeId(), id);
        order.transitionTo(OrderStatus.READY);
        return transitioned(actor, order, "ORDER_READY");
    }

    /** Entrega: consume la reserva y registra la salida definitiva (movimiento SALE). */
    @Transactional
    public OrderResponse complete(AuthenticatedUser actor, Long id) {
        CustomerOrder order = require(actor.storeId(), id);
        order.transitionTo(OrderStatus.COMPLETED);
        inventory.consumeForOrder(actor.storeId(), order.getId(), actor.id());
        return transitioned(actor, order, "ORDER_COMPLETED");
    }

    @Transactional
    public OrderResponse cancel(AuthenticatedUser actor, Long id, String reason) {
        CustomerOrder order = require(actor.storeId(), id);
        boolean hadReservation = order.getStatus().holdsReservation();
        order.transitionTo(OrderStatus.CANCELLED);
        order.setCancellationReason(reason == null || reason.isBlank() ? null : reason.trim());
        if (hadReservation) inventory.releaseForOrder(actor.storeId(), order.getId());
        return transitioned(actor, order, "ORDER_CANCELLED");
    }

    @Transactional
    public OrderResponse updateNotes(AuthenticatedUser actor, Long id, String notes) {
        CustomerOrder order = require(actor.storeId(), id);
        order.setInternalNotes(notes == null || notes.isBlank() ? null : notes.trim());
        audit.record(actor, "ORDER_NOTES_UPDATED", "ORDER", order.getId(), Map.of());
        return toResponse(order);
    }

    private OrderResponse transitioned(AuthenticatedUser actor, CustomerOrder order, String action) {
        Map<String, Object> details = new HashMap<>();
        details.put("orderNumber", order.getOrderNumber());
        details.put("status", order.getStatus().name());
        if (order.getCancellationReason() != null) details.put("reason", order.getCancellationReason());
        audit.record(actor, action, "ORDER", order.getId(), details);
        return toResponse(order);
    }

    private CustomerOrder require(Long storeId, Long id) {
        return orders.findByIdAndStoreId(id, storeId).orElseThrow(() -> new NotFoundException("Pedido", id));
    }

    private String uniqueNumber(Long storeId, Store store) {
        ZoneId zone = ZoneId.of(store.getTimezone());
        for (int i = 0; i < 5; i++) {
            String n = numbers.next(zone);
            if (!orders.existsByStoreIdAndOrderNumber(storeId, n)) return n;
        }
        throw new IllegalStateException("No fue posible generar un número de pedido único");
    }

    private OrderResponse toResponse(CustomerOrder o) {
        Store store = storeContext.store(o.getStoreId());
        String phone = o.getCustomer() == null ? null : o.getCustomer().getPhone();
        List<String> actions = new ArrayList<>();
        for (OrderStatus target : List.of(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY,
                OrderStatus.COMPLETED, OrderStatus.CANCELLED)) {
            if (o.getStatus().canTransitionTo(target)) actions.add(target.name());
        }
        return new OrderResponse(o.getId(), o.getOrderNumber(), o.getStatus(), o.getPickupStatus().name(),
                o.getCustomer() == null ? null : o.getCustomer().getFullName(), phone, o.getCustomerNotes(),
                o.getInternalNotes(), o.getCancellationReason(), o.getSubtotal(), o.getTotal(), o.getCreatedAt(),
                o.getUpdatedAt(), o.getConfirmedAt(), o.getCompletedAt(),
                o.getItems().stream().map(OrderItemResponse::from).toList(), actions,
                whatsapp.link(phone, whatsapp.statusUpdate(store.getName(), o)));
    }
}
