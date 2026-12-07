package com.silverstore.order.dto;

import com.silverstore.order.entity.CustomerOrder;
import com.silverstore.order.entity.OrderItem;
import com.silverstore.order.entity.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record OrderLineRequest(@NotNull Long variantId, @Min(1) @Max(20) int quantity) {}

    public record CreateOrderRequest(
            @NotBlank @Size(max = 150) String customerName,
            @NotBlank @Pattern(regexp = "^[+0-9 ()-]{10,20}$", message = "teléfono inválido") String customerPhone,
            @Size(max = 1000) String notes,
            @NotEmpty @Size(max = 30) List<@Valid OrderLineRequest> items) {}

    public record OrderCreatedResponse(String orderNumber, BigDecimal total, String whatsappUrl, String message) {}

    public record CancelOrderRequest(@Size(max = 250) String reason) {}

    public record InternalNotesRequest(@Size(max = 2000) String internalNotes) {}

    public record OrderItemResponse(Long id, Long variantId, String productName, String variantDescription,
                                    String sku, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        public static OrderItemResponse from(OrderItem i) {
            return new OrderItemResponse(i.getId(), i.getVariantId(), i.getProductName(), i.getVariantDescription(),
                    i.getSku(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal());
        }
    }

    public record OrderSummaryResponse(Long id, String orderNumber, OrderStatus status, String pickupStatus,
                                       String customerName, String customerPhone, BigDecimal total,
                                       Instant createdAt) {
        public static OrderSummaryResponse from(CustomerOrder o) {
            return new OrderSummaryResponse(o.getId(), o.getOrderNumber(), o.getStatus(), o.getPickupStatus().name(),
                    o.getCustomer() == null ? null : o.getCustomer().getFullName(),
                    o.getCustomer() == null ? null : o.getCustomer().getPhone(), o.getTotal(), o.getCreatedAt());
        }
    }

    public record OrderResponse(Long id, String orderNumber, OrderStatus status, String pickupStatus,
                                String customerName, String customerPhone, String customerNotes,
                                String internalNotes, String cancellationReason, BigDecimal subtotal,
                                BigDecimal total, Instant createdAt, Instant updatedAt, Instant confirmedAt,
                                Instant completedAt, List<OrderItemResponse> items, List<String> availableActions,
                                String customerWhatsappUrl) {}
}
