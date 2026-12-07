package com.silverstore.order.entity;

import com.silverstore.common.exception.BusinessException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customer_orders")
public class CustomerOrder {

    public enum PickupStatus { NOT_READY, READY, PICKED_UP }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "store_id", nullable = false, updatable = false)
    private Long storeId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;
    @Column(name = "order_number", updatable = false)
    private String orderNumber;
    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.PENDING;
    @Enumerated(EnumType.STRING)
    @Column(name = "pickup_status")
    private PickupStatus pickupStatus = PickupStatus.NOT_READY;
    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    @Column(name = "customer_notes")
    private String customerNotes;
    @Column(name = "internal_notes")
    private String internalNotes;
    @Column(name = "cancellation_reason")
    private String cancellationReason;
    @Column(name = "confirmed_at")
    private Instant confirmedAt;
    @Column(name = "completed_at")
    private Instant completedAt;
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    protected CustomerOrder() {}

    public CustomerOrder(Long storeId, Customer customer, String orderNumber, String customerNotes) {
        this.storeId = storeId;
        this.customer = customer;
        this.orderNumber = orderNumber;
        this.customerNotes = customerNotes;
    }

    @PrePersist
    void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }

    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public void addItem(OrderItem item) {
        items.add(item);
        subtotal = subtotal.add(item.getLineTotal());
        total = subtotal;
    }

    public void transitionTo(OrderStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new BusinessException("INVALID_ORDER_TRANSITION",
                    "No se puede pasar el pedido de " + status + " a " + target);
        }
        status = target;
        Instant now = Instant.now();
        switch (target) {
            case CONFIRMED -> confirmedAt = now;
            case READY -> pickupStatus = PickupStatus.READY;
            case COMPLETED -> { pickupStatus = PickupStatus.PICKED_UP; completedAt = now; }
            case CANCELLED, EXPIRED -> pickupStatus = PickupStatus.NOT_READY;
            default -> { }
        }
    }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public Customer getCustomer() { return customer; }
    public String getOrderNumber() { return orderNumber; }
    public OrderStatus getStatus() { return status; }
    public PickupStatus getPickupStatus() { return pickupStatus; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getTotal() { return total; }
    public String getCustomerNotes() { return customerNotes; }
    public String getInternalNotes() { return internalNotes; }
    public void setInternalNotes(String internalNotes) { this.internalNotes = internalNotes; }
    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
    public Instant getConfirmedAt() { return confirmedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<OrderItem> getItems() { return items; }
}
